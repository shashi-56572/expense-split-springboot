package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Request bodies ek hi file me rakhe hain taaki chhoti-chhoti classes ke liye
 * 4 alag files na banani pade. Har class bas wahi fields hold karti hai jo
 * frontend JSON me bhejta hai.
 */
public class Requests {

    /** POST /api/users ka body: { "name": "...", "email": "..." } */
    public static class CreateUserRequest {
        public String name;
        public String email;
    }

    /** POST /api/groups ka body: { "name": "..." } */
    public static class CreateGroupRequest {
        public String name;
    }

    /** POST /api/groups/{id}/members ka body: { "userId": 3 } */
    public static class AddMemberRequest {
        public Long userId;
    }

    /**
     * POST /api/groups/{id}/expenses ka body:
     * {
     *   "description": "Pizza",
     *   "amount": 900,
     *   "paidByUserId": 1,
     *   "participantIds": [1, 2, 3],
     *   "spentOn": "2026-12-18"
     * }
     */
    public static class AddExpenseRequest {
        public String description;
        public BigDecimal amount;
        public Long paidByUserId;
        public List<Long> participantIds;
        public LocalDate spentOn;
    }
}
