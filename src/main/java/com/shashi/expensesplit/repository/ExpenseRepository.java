package com.shashi.expensesplit.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Expense;

/**
 * Expense ke liye database access.
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * Method ka naam hi query hai:
     * SELECT * FROM expense WHERE group_id = ? ORDER BY spent_on DESC, id DESC
     * Matlab ek group ke saare kharch, naye pehle.
     */
    List<Expense> findByGroupIdOrderBySpentOnDescIdDesc(Long groupId);
}
