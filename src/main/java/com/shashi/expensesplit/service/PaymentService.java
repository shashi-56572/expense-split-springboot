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
 * Razorpay (test mode) se settle-up payment.
 *
 * Poora flow 3 step me hota hai:
 *  1. createOrder()  -> hum Razorpay par "order" banate hain (kitna paisa, kis currency me)
 *  2. frontend       -> Razorpay checkout popup kholta hai, user test card se pay karta hai
 *  3. verifyPayment()-> Razorpay jo signature bhejta hai usko hum apne secret se check karte hain,
 *                       sahi hua to payment ko PAID mark karte hain
 *
 * Step 3 sabse important hai: bina signature check ke koi bhi banda API call karke
 * "maine paisa de diya" bol sakta tha. Signature Razorpay ke secret se banta hai,
 * jo sirf server ke paas hota hai.
 *
 * MOCK MODE: agar application.properties me Razorpay test keys nahi daali gayi,
 * to app khud se ek fake order banata hai aur "simulate payment" button dikhata hai.
 * Isse bina account banaye poora flow chalta hai. Asli test keys daalte hi
 * (razorpay.key.id / razorpay.key.secret) ye khud real Razorpay checkout use karega.
 */
@Service
public class PaymentService {

    private static final String RAZORPAY_ORDERS_URL = "https://api.razorpay.com/v1/orders";

    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    // RestTemplate = Java se HTTP call karne ka simple tarika (yahan Razorpay ki API ko call karte hain)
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

    /** Keys nahi hain to mock mode (sirf development ke liye) */
    public boolean isMockMode() {
        return keyId == null || keyId.trim().isEmpty() || keySecret == null || keySecret.trim().isEmpty();
    }

    /** Step 1: order banao */
    @Transactional
    public CreateOrderResponse createOrder(Group group, User me, CreateOrderRequest request) {
        if (request.toUserId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "toUserId chahiye (kisko paisa dena hai)");
        }
        if (request.amount == null || request.amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amount 0 se bada hona chahiye");
        }
        if (request.toUserId.equals(me.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Khud ko paisa nahi bhej sakte");
        }

        User to = userRepository.findById(request.toUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Jisko paisa dena hai wo user nahi mila"));

        boolean toIsMember = group.getMembers().stream().anyMatch(m -> m.getId().equals(to.getId()));
        if (!toIsMember) {
            throw new ApiException(HttpStatus.BAD_REQUEST, to.getName() + " is group ka member nahi hai");
        }

        // Paisa hamesha 2 decimal tak (500.5 -> 500.50)
        BigDecimal amount = request.amount.setScale(2, RoundingMode.HALF_UP);

        String orderId = isMockMode() ? "order_mock_" + randomId() : createRazorpayOrder(amount);

        Payment payment = new Payment(group, me, to, amount, Payment.STATUS_CREATED, orderId, LocalDateTime.now());
        paymentRepository.save(payment);

        CreateOrderResponse response = new CreateOrderResponse();
        response.paymentId = payment.getId();
        response.orderId = orderId;
        response.amount = amount;
        response.currency = "INR";
        response.keyId = isMockMode() ? null : keyId;   // key id public hoti hai (secret nahi)
        response.mock = isMockMode();
        response.toName = to.getName();
        return response;
    }

    /**
     * Razorpay par asli order banata hai.
     * Amount Razorpay "paise" me leta hai, isliye rupaye * 100 karte hain.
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
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay ne order id nahi di");
            }
            return id.toString();
        } catch (RestClientException ex) {
            // Network error ya galat keys
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Razorpay se baat nahi hui: " + ex.getMessage());
        }
    }

    /** Step 3: Razorpay ke signature ko verify karo aur payment PAID mark karo */
    @Transactional
    public Payment verifyPayment(Group group, User me, VerifyPaymentRequest request) {
        if (request.orderId == null || request.paymentId == null || request.signature == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "orderId, paymentId aur signature teeno chahiye");
        }

        Payment payment = paymentRepository.findByRazorpayOrderId(request.orderId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Is order ki payment nahi mili"));

        checkPaymentBelongsTo(payment, group, me);

        // Pehle se PAID hai to dobara mat karo (idempotent)
        if (Payment.STATUS_PAID.equals(payment.getStatus())) {
            return payment;
        }

        /*
         * Razorpay ka rule: signature = HMAC_SHA256(order_id + "|" + payment_id, key_secret)
         * Hum wahi calculation apne secret se karte hain. Match hua matlab
         * payment sach me Razorpay se hua hai, kisi ne nakli request nahi bheji.
         */
        String expected = hmacSha256Hex(request.orderId + "|" + request.paymentId, keySecret);
        if (!expected.equals(request.signature)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Payment signature match nahi hui");
        }

        payment.setStatus(Payment.STATUS_PAID);
        payment.setRazorpayPaymentId(request.paymentId);
        return paymentRepository.save(payment);
    }

    /**
     * Mock mode me "payment ho gaya" simulate karta hai.
     * Asli keys lage hone par ye endpoint 400 deta hai - taaki galti se
     * bina paisa diye balance clear na ho jaye.
     */
    @Transactional
    public Payment mockPay(Group group, User me, Long paymentId) {
        if (!isMockMode()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Mock payment band hai: Razorpay keys lagi hui hain");
        }

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Payment nahi mili"));

        checkPaymentBelongsTo(payment, group, me);

        if (Payment.STATUS_PAID.equals(payment.getStatus())) {
            return payment;
        }

        payment.setStatus(Payment.STATUS_PAID);
        payment.setRazorpayPaymentId("pay_mock_" + randomId());
        return paymentRepository.save(payment);
    }

    /** Payment isi group ki hai aur isi user ne shuru ki thi - security check */
    private void checkPaymentBelongsTo(Payment payment, Group group, User me) {
        if (!payment.getGroup().getId().equals(group.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Ye payment is group ki nahi hai");
        }
        if (!payment.getFromUser().getId().equals(me.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Sirf paisa bhejne wala hi payment confirm kar sakta hai");
        }
    }

    /**
     * HMAC-SHA256 ka hex string.
     * HMAC = ek "chabi" (secret) wala hash: bina secret ke koi same hash nahi bana sakta.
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
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Signature nahi bana: " + ex.getMessage());
        }
    }

    private String randomId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 14);
    }
}
