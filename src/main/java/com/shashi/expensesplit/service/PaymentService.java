package com.shashi.expensesplit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.shashi.expensesplit.dto.PaymentDtos.CreateOrderRequest;
import com.shashi.expensesplit.dto.PaymentDtos.CreateOrderResponse;
import com.shashi.expensesplit.dto.PaymentDtos.VerifyPaymentRequest;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.Payment;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.PaymentRepository;
import com.shashi.expensesplit.repository.UserRepository;

/**
 * Settle-up payments through Razorpay (test mode).
 *
 * The whole flow has 3 steps:
 *  1. createOrder()   -> we create an "order" on Razorpay (how much, which currency)
 *  2. frontend        -> opens the Razorpay checkout popup, the user pays with a test card
 *  3. verifyPayment() -> we check the signature Razorpay sends against our secret,
 *                        and mark the payment PAID only if it matches
 *
 * Step 3 is the important one: without the signature check anyone could call the API
 * and claim "I paid". The signature is built with the Razorpay secret,
 * which only the server has.
 *
 * MOCK MODE: if no Razorpay test keys are set in application.properties,
 * the app creates a fake order itself and shows a "simulate payment" button.
 * That keeps the whole flow runnable without an account. As soon as real test keys are
 * added (razorpay.key.id / razorpay.key.secret) it uses the real Razorpay checkout.
 */
@Service
public class PaymentService {

    private static final String RAZORPAY_ORDERS_URL = "https://api.razorpay.com/v1/orders";

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    // RestTemplate = the simple way to make an HTTP call from Java (here we call the Razorpay API)
    private final RestTemplate restTemplate = new RestTemplate();

    private final String keyId;
    private final String keySecret;

    public PaymentService(PaymentRepository paymentRepository,
                          UserRepository userRepository,
                          @Value("${razorpay.key.id:}") String keyId,
                          @Value("${razorpay.key.secret:}") String keySecret) {
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    /** No keys means mock mode (development only) */
    public boolean isMockMode() {
        return keyId == null || keyId.trim().isEmpty() || keySecret == null || keySecret.trim().isEmpty();
    }

    /** Step 1: create the order */
    @Transactional
    public CreateOrderResponse createOrder(Group group, User me, CreateOrderRequest request) {
        if (request.toUserId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "toUserId is required (who receives the money)");
        }
        if (request.amount == null || request.amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amount must be greater than 0");
        }
        if (request.toUserId.equals(me.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot send money to yourself");
        }

        User to = userRepository.findById(request.toUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "The receiving user was not found"));

        boolean toIsMember = group.getMembers().stream().anyMatch(m -> m.getId().equals(to.getId()));
        if (!toIsMember) {
            throw new ApiException(HttpStatus.BAD_REQUEST, to.getName() + " is not a member of this group");
        }

        // Money always with 2 decimals (500.5 -> 500.50)
        BigDecimal amount = request.amount.setScale(2, RoundingMode.HALF_UP);

        String orderId = isMockMode() ? "order_mock_" + randomId() : createRazorpayOrder(amount);

        Payment payment = new Payment(group, me, to, amount, Payment.STATUS_CREATED, orderId, LocalDateTime.now());
        paymentRepository.save(payment);

        CreateOrderResponse response = new CreateOrderResponse();
        response.paymentId = payment.getId();
        response.orderId = orderId;
        response.amount = amount;
        response.currency = "INR";
        response.keyId = isMockMode() ? null : keyId;   // the key id is public (the secret is not)
        response.mock = isMockMode();
        response.toName = to.getName();
        return response;
    }

    /**
     * Creates the real order on Razorpay.
     * Razorpay takes the amount in paise, so rupees * 100.
     */
    private String createRazorpayOrder(BigDecimal amount) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBasicAuth(keyId, keySecret);       // Razorpay basic auth: key_id + key_secret
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("amount", amount.multiply(BigDecimal.valueOf(100)).intValueExact());
        body.put("currency", "INR");
        body.put("receipt", "rcpt_" + System.currentTimeMillis());

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    RAZORPAY_ORDERS_URL, new HttpEntity<>(body, headers), Map.class);

            Object id = response.getBody() == null ? null : response.getBody().get("id");
            if (id == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay did not return an order id");
            }
            return id.toString();
        } catch (RestClientException ex) {
            // network error or wrong keys
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach Razorpay: " + ex.getMessage());
        }
    }

    /** Step 3: verify the Razorpay signature and mark the payment PAID */
    @Transactional
    public Payment verifyPayment(Group group, User me, VerifyPaymentRequest request) {
        if (request.orderId == null || request.paymentId == null || request.signature == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "orderId, paymentId and signature are all required");
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(request.orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No payment found for this order"));

        checkPaymentBelongsTo(payment, group, me);

        // already PAID, do nothing (idempotent)
        if (Payment.STATUS_PAID.equals(payment.getStatus())) {
            return payment;
        }

        /*
         * Razorpay's rule: signature = HMAC_SHA256(order_id + "|" + payment_id, key_secret)
         * We do the same calculation with our secret. If it matches, the payment
         * really came from Razorpay and nobody sent a fake request.
         */
        String expected = hmacSha256Hex(request.orderId + "|" + request.paymentId, keySecret);
        if (!expected.equals(request.signature)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment signature did not match");
        }

        payment.setStatus(Payment.STATUS_PAID);
        payment.setRazorpayPaymentId(request.paymentId);
        return paymentRepository.save(payment);
    }

    /**
     * Simulates "payment done" in mock mode.
     * With real keys configured this endpoint returns 400, so a balance
     * can never be cleared without paying by accident.
     */
    @Transactional
    public Payment mockPay(Group group, User me, Long paymentId) {
        if (!isMockMode()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mock payment is disabled: Razorpay keys are configured");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment not found"));

        checkPaymentBelongsTo(payment, group, me);

        if (Payment.STATUS_PAID.equals(payment.getStatus())) {
            return payment;
        }

        payment.setStatus(Payment.STATUS_PAID);
        payment.setRazorpayPaymentId("pay_mock_" + randomId());
        return paymentRepository.save(payment);
    }

    /** The payment belongs to this group and was started by this user - security check */
    private void checkPaymentBelongsTo(Payment payment, Group group, User me) {
        if (!payment.getGroup().getId().equals(group.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This payment does not belong to this group");
        }
        if (!payment.getFromUser().getId().equals(me.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the payer can confirm this payment");
        }
    }

    /**
     * The hex string of an HMAC-SHA256.
     * HMAC = a hash with a key: without the secret nobody can produce the same hash.
     */
    private String hmacSha256Hex(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] result = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            StringBuilder hex = new StringBuilder();
            for (byte b : result) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not build the signature: " + ex.getMessage());
        }
    }

    private String randomId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 14);
    }
}
