package com.shashi.expensesplit.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.shashi.expensesplit.model.Expense;

/**
 * Database access for expenses.
 */
public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    /**
     * The method name is the query:
     * SELECT * FROM expense WHERE group_id = ? ORDER BY spent_on DESC, id DESC
     * i.e. all expenses of one group, newest first.
     */
    List<Expense> findByGroupIdOrderBySpentOnDescIdDesc(Long groupId);
}
