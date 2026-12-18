package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.shashi.expensesplit.model.Payment;

/**
 * Payment flow ki request/response classes.
 */
public class PaymentDtos {

    /** POST /api/groups/{id}/payments/order ka body */
    public static class CreateOrderRequest {
        public Long toUserId;      // kisko paisa dena hai
        public BigDecimal amount;  // kitna
    }

    /**
     * Order banne ke baad frontend ko ye milta hai.
     * mock = true ka matlab Razorpay keys nahi lagi hain, isliye
     * app "simulate payment" button dikhata hai (asli paisa nahi jata).
     */
    public static class CreateOrderResponse {
        public Long paymentId;     // hamare database ki payment row
        public String orderId;     // Razorpay order id
        public BigDecimal amount;
        public String currency;
        public String keyId;       // Razorpay key id (frontend checkout ke liye)
        public boolean mock;
        public String toName;
    }

    /** POST /api/groups/{id}/payments/verify ka body (Razorpay checkout se aata hai) */
    public static class VerifyPaymentRequest {
        public String orderId;
        public String paymentId;
        public String signature;
    }

    /** Payment ka response */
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
