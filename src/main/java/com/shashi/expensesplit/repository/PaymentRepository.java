package com.shashi.expensesplit.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Payment;

/**
 * Database operations for payments.
 */
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    // Find a payment by its Razorpay order id (needed while verifying)
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);

    // All payments of a group, newest first
    List<Payment> findByGroupIdOrderByIdDesc(Long groupId);

    // Only PAID payments (used for the balance)
    List<Payment> findByGroupIdAndStatus(Long groupId, String status);
}
