package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.shashi.expensesplit.model.Expense;
import com.shashi.expensesplit.model.ExpenseShare;

/**
 * Response for one expense, together with every share of it.
 */
public class ExpenseDto {

    public Long id;
    public String description;
    public BigDecimal amount;
    public LocalDate spentOn;
    public Long paidByUserId;
    public String paidByName;
    public List<ShareDto> shares = new ArrayList<>();

    public static class ShareDto {
        public Long userId;
        public String userName;
        public BigDecimal amount;

        public ShareDto(Long userId, String userName, BigDecimal amount) {
            this.userId = userId;
            this.userName = userName;
            this.amount = amount;
        }
    }

    public static ExpenseDto from(Expense expense) {
        ExpenseDto dto = new ExpenseDto();
        dto.id = expense.getId();
        dto.description = expense.getDescription();
        dto.amount = expense.getAmount();
        dto.spentOn = expense.getSpentOn();
        dto.paidByUserId = expense.getPaidBy().getId();
        dto.paidByName = expense.getPaidBy().getName();
        for (ExpenseShare share : expense.getShares()) {
            dto.shares.add(new ShareDto(
                    share.getUser().getId(),
                    share.getUser().getName(),
                    share.getAmount()));
        }
        return dto;
    }
}
