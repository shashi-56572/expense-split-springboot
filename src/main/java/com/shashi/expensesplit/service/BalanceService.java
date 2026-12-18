package com.shashi.expensesplit.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.shashi.expensesplit.dto.GroupBalanceDto;
import com.shashi.expensesplit.dto.GroupBalanceDto.MemberBalanceDto;
import com.shashi.expensesplit.dto.GroupBalanceDto.SettlementDto;
import com.shashi.expensesplit.model.Expense;
import com.shashi.expensesplit.model.ExpenseShare;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.Payment;
import com.shashi.expensesplit.model.User;

/**
 * What BalanceService does: work out "who owes whom".
 *
 * Three things are counted:
 *  1. How much each person paid -> that adds to their balance
 *  2. How much each person's share was -> that subtracts from their balance
 *  3. Settle-up payments already PAID -> the sender's debt drops, the receiver's credit drops
 *
 * After that a short "settle up" list is built (with as few transfers as possible).
 */
@Service
public class BalanceService {

    public GroupBalanceDto calculate(Group group, List<Expense> expenses, List<Payment> paidPayments) {
        // Step 1: every member starts at 0
        Map<Long, BigDecimal> net = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (User member : group.getMembers()) {
            net.put(member.getId(), BigDecimal.ZERO);
            names.put(member.getId(), member.getName());
        }

        BigDecimal totalSpent = BigDecimal.ZERO;

        // For every expense: the payer gets plus, every participant gets minus
        for (Expense expense : expenses) {
            totalSpent = totalSpent.add(expense.getAmount());

            add(net, names, expense.getPaidBy().getId(), expense.getPaidBy().getName(), expense.getAmount());

            for (ExpenseShare share : expense.getShares()) {
                add(net, names, share.getUser().getId(), share.getUser().getName(), share.getAmount().negate());
            }
        }

        // Subtract the money already settled through Razorpay
        for (Payment payment : paidPayments) {
            // the sender's debt went down (+)
            add(net, names, payment.getFromUser().getId(), payment.getFromUser().getName(), payment.getAmount());
            // the receiver got the money (-)
            add(net, names, payment.getToUser().getId(), payment.getToUser().getName(), payment.getAmount().negate());
        }

        // Step 2: build the response
        GroupBalanceDto result = new GroupBalanceDto();
        result.groupId = group.getId();
        result.groupName = group.getName();
        result.totalSpent = totalSpent;

        for (Map.Entry<Long, BigDecimal> entry : net.entrySet()) {
            result.members.add(new MemberBalanceDto(entry.getKey(), names.get(entry.getKey()), entry.getValue()));
        }

        result.settlements = settleUp(net, names);
        return result;
    }

    /** Adds an amount to one user's balance (creates the entry for a new user) */
    private void add(Map<Long, BigDecimal> net, Map<Long, String> names, Long userId, String name, BigDecimal amount) {
        BigDecimal current = net.getOrDefault(userId, BigDecimal.ZERO);
        net.put(userId, current.add(amount));
        names.putIfAbsent(userId, name);
    }

    /**
     * Greedy settle-up:
     * - someone who owes (negative balance) = debtor
     * - someone who is owed (positive balance) = creditor
     * - match the biggest debtor with the biggest creditor, transfer the smaller amount,
     *   then reduce both balances. Repeat while anything is left.
     *
     * This always works because all balances sum to 0,
     * and the number of transfers stays at (n-1) or less.
     */
    private List<SettlementDto> settleUp(Map<Long, BigDecimal> net, Map<Long, String> names) {
        List<MemberBalanceDto> debtors = new ArrayList<>();
        List<MemberBalanceDto> creditors = new ArrayList<>();

        for (Map.Entry<Long, BigDecimal> entry : net.entrySet()) {
            BigDecimal value = entry.getValue();
            if (value.compareTo(BigDecimal.ZERO) < 0) {
                debtors.add(new MemberBalanceDto(entry.getKey(), names.get(entry.getKey()), value.negate()));
            } else if (value.compareTo(BigDecimal.ZERO) > 0) {
                creditors.add(new MemberBalanceDto(entry.getKey(), names.get(entry.getKey()), value));
            }
        }

        // Biggest amount first (descending)
        Comparator<MemberBalanceDto> byAmountDesc = (a, b) -> b.net.compareTo(a.net);
        debtors.sort(byAmountDesc);
        creditors.sort(byAmountDesc);

        List<SettlementDto> settlements = new ArrayList<>();
        int d = 0;
        int c = 0;

        while (d < debtors.size() && c < creditors.size()) {
            MemberBalanceDto debtor = debtors.get(d);
            MemberBalanceDto creditor = creditors.get(c);

            // transfer the smaller of the two amounts
            BigDecimal amount = debtor.net.min(creditor.net);

            settlements.add(new SettlementDto(
                    debtor.userId, debtor.name,
                    creditor.userId, creditor.name,
                    amount));

            debtor.net = debtor.net.subtract(amount);
            creditor.net = creditor.net.subtract(amount);

            if (debtor.net.compareTo(BigDecimal.ZERO) == 0) {
                d++;
            }
            if (creditor.net.compareTo(BigDecimal.ZERO) == 0) {
                c++;
            }
        }

        return settlements;
    }
}
