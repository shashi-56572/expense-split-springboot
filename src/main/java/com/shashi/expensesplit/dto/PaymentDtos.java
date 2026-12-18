package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.shashi.expensesplit.model.Payment;

/**
 * Request/response classes for the payment flow.
 */
public class PaymentDtos {

    /** Body of POST /api/groups/{id}/payments/order */
    public static class CreateOrderRequest {
        public Long toUserId;      // who receives the money
        public BigDecimal amount;  // kitna
    }

    /**
     * What the frontend gets after an order is created.
     * mock = true means no Razorpay keys are configured, so the app
     * shows a "simulate payment" button instead (no real money moves).
     */
    public static class CreateOrderResponse {
        public Long paymentId;     // our own payment row in the database
        public String orderId;     // Razorpay order id
        public BigDecimal amount;
        public String currency;
        public String keyId;       // Razorpay key id (used by the frontend checkout)
        public boolean mock;
        public String toName;
    }

    /** Body of POST /api/groups/{id}/payments/verify (comes from the Razorpay checkout) */
    public static class VerifyPaymentRequest {
        public String orderId;
        public String paymentId;
        public String signature;
    }

    /** Response for a payment */
    public static class PaymentDto {
        public Long id;
        public String fromName;
        public String toName;
        public BigDecimal amount;
        public String status;
        public String razorpayPaymentId;
        public LocalDateTime createdAt;

        public static PaymentDto from(Payment payment) {
            PaymentDto dto = new PaymentDto();
            dto.id = payment.getId();
            dto.fromName = payment.getFromUser().getName();
            dto.toName = payment.getToUser().getName();
            dto.amount = payment.getAmount();
            dto.status = payment.getStatus();
            dto.razorpayPaymentId = payment.getRazorpayPaymentId();
            dto.createdAt = payment.getCreatedAt();
            return dto;
        }
    }
}
