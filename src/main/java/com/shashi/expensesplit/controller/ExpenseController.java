package com.shashi.expensesplit.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.model.Expense;
import com.shashi.expensesplit.repository.ExpenseRepository;
import com.shashi.expensesplit.security.GroupGuard;
import com.shashi.expensesplit.security.SecurityUtils;
import com.shashi.expensesplit.service.ApiException;

/**
 * DELETE /api/expenses/{id}
 * Expense ko delete karne ke liye alag controller, kyunki URL group ke andar nahi hai.
 */
@RestController
@RequestMapping("/api/expenses")
public class ExpenseController {

    private final ExpenseRepository expenseRepository;
    private final GroupGuard groupGuard;

    public ExpenseController(ExpenseRepository expenseRepository, GroupGuard groupGuard) {
        this.expenseRepository = expenseRepository;
        this.groupGuard = groupGuard;
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long id) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Expense nahi mila"));

        // Sirf us group ka member delete kar sakta hai
        groupGuard.requireMember(expense.getGroup(), SecurityUtils.currentUser());

        expenseRepository.delete(expense);
        return ResponseEntity.noContent().build(); // 204 = kuch return nahi karna
    }
}
