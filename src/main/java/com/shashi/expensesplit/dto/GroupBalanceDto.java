package com.shashi.expensesplit.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Balance ka response:
 *  - members: har banda overall kitna "plus" (lena hai) ya "minus" (dena hai) me hai
 *  - settlements: kaun kisko kitna paisa de, iski simple list
 */
public class GroupBalanceDto {

    public Long groupId;
    public String groupName;
    public BigDecimal totalSpent;
    public List<MemberBalanceDto> members = new ArrayList<>();
    public List<SettlementDto> settlements = new ArrayList<>();

    public static class MemberBalanceDto {
        public Long userId;
        public String name;
        public BigDecimal net; // plus = lena hai, minus = dena hai

        public MemberBalanceDto(Long userId, String name, BigDecimal net) {
            this.userId = userId;
            this.name = name;
            this.net = net;
        }
    }

    public static class SettlementDto {
        public Long fromUserId;
        public String fromName;
        public Long toUserId;
        public String toName;
        public BigDecimal amount;

        public SettlementDto(Long fromUserId, String fromName, Long toUserId, String toName, BigDecimal amount) {
            this.fromUserId = fromUserId;
            this.fromName = fromName;
            this.toUserId = toUserId;
            this.toName = toName;
            this.amount = amount;
        }
    }
}
