package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * All request bodies live in one file, so we do not need four tiny files.
 * Each class holds only the fields the frontend sends as JSON.
 */
public class Requests {

    /** Body of POST /api/users: { "name": "...", "email": "..." } */
    public static class CreateUserRequest {
        public String name;
        public String email;
    }

    /** Body of POST /api/groups: { "name": "..." } */
    public static class CreateGroupRequest {
        public String name;
    }

    /** Body of POST /api/groups/{id}/members: { "userId": 3 } */
    public static class AddMemberRequest {
        public Long userId;
    }

    /**
     * Body of POST /api/groups/{id}/expenses:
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
