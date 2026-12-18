package com.shashi.expensesplit.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Payment;

/**
 * Payment ke database operations.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Razorpay order id se payment dhundo (verify karte waqt chahiye)
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    // Ek group ki saari payments, naye pehle
    List<Payment> findByGroupIdOrderByIdDesc(Long groupId);

    // Sirf PAID payments (balance nikalne ke liye)
    List<Payment> findByGroupIdAndStatus(Long groupId, String status);
}
