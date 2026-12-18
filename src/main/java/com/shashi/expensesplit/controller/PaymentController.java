package com.shashi.expensesplit.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.dto.PaymentDtos.CreateOrderRequest;
import com.shashi.expensesplit.dto.PaymentDtos.CreateOrderResponse;
import com.shashi.expensesplit.dto.PaymentDtos.PaymentDto;
import com.shashi.expensesplit.dto.PaymentDtos.VerifyPaymentRequest;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.Payment;
import com.shashi.expensesplit.repository.PaymentRepository;
import com.shashi.expensesplit.security.GroupGuard;
import com.shashi.expensesplit.security.SecurityUtils;
import com.shashi.expensesplit.service.PaymentService;

/**
 * Settle-up payment ke endpoints. Har endpoint se pehle GroupGuard check karta hai
 * ki logged-in user us group ka member hai.
 *
 *  POST /api/groups/{id}/payments/order          -> order banao
 *  POST /api/groups/{id}/payments/verify         -> Razorpay signature verify karo (asli flow)
 *  POST /api/groups/{id}/payments/{pid}/mock-pay -> mock mode me payment simulate karo
 *  GET  /api/groups/{id}/payments                -> payment history
 */
@RestController
@RequestMapping("/api/groups/{groupId}/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final PaymentRepository paymentRepository;
    private final GroupGuard groupGuard;

    public PaymentController(PaymentService paymentService,
                             PaymentRepository paymentRepository,
                             GroupGuard groupGuard) {
        this.paymentService = paymentService;
        this.paymentRepository = paymentRepository;
        this.groupGuard = groupGuard;
    }

    @PostMapping("/order")
    public ResponseEntity<CreateOrderResponse> createOrder(@PathVariable Long groupId,
                                                           @RequestBody CreateOrderRequest request) {
        Group group = groupGuard.loadForMember(groupId);
        CreateOrderResponse response = paymentService.createOrder(group, SecurityUtils.currentUser(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/verify")
    public PaymentDto verify(@PathVariable Long groupId, @RequestBody VerifyPaymentRequest request) {
        Group group = groupGuard.loadForMember(groupId);
        Payment payment = paymentService.verifyPayment(group, SecurityUtils.currentUser(), request);
        return PaymentDto.from(payment);
    }

    @PostMapping("/{paymentId}/mock-pay")
    public PaymentDto mockPay(@PathVariable Long groupId, @PathVariable Long paymentId) {
        Group group = groupGuard.loadForMember(groupId);
        Payment payment = paymentService.mockPay(group, SecurityUtils.currentUser(), paymentId);
        return PaymentDto.from(payment);
    }

    @GetMapping
    public List<PaymentDto> list(@PathVariable Long groupId) {
        groupGuard.loadForMember(groupId);
        return paymentRepository.findByGroupIdOrderByIdDesc(groupId)
                .stream()
                .map(PaymentDto::from)
                .collect(Collectors.toList());
    }
}
