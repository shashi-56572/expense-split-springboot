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
 * BalanceService ka kaam: "kaun kisko kitna de" nikalna.
 *
 * Teen cheezein count hoti hain:
 *  1. Kisne kitna paya  -> uska balance plus
 *  2. Kiska kitna hissa bana (share) -> uska balance minus
 *  3. Jo settle-up payment ho chuka (PAID) -> bhejne wale ka minus kam, lene wale ka plus kam
 *
 * Uske baad chhoti "settle up" list banti hai (kam se kam transfers).
 */
@Service
public class BalanceService {

    public GroupBalanceDto calculate(Group group, List<Expense> expenses, List<Payment> paidPayments) {
        // Step 1: har member ka balance 0 se shuru
        Map<Long, BigDecimal> net = new LinkedHashMap<>();
        Map<Long, String> names = new LinkedHashMap<>();
        for (User member : group.getMembers()) {
            net.put(member.getId(), BigDecimal.ZERO);
            names.put(member.getId(), member.getName());
        }

        BigDecimal totalSpent = BigDecimal.ZERO;

        // Har expense ke liye: jisne paya usko plus, har participant ko minus
        for (Expense expense : expenses) {
            totalSpent = totalSpent.add(expense.getAmount());

            add(net, names, expense.getPaidBy().getId(), expense.getPaidBy().getName(), expense.getAmount());

            for (ExpenseShare share : expense.getShares()) {
                add(net, names, share.getUser().getId(), share.getUser().getName(), share.getAmount().negate());
            }
        }

        // Jo paisa Razorpay se settle ho chuka hai, wo balance se hatao
        for (Payment payment : paidPayments) {
            // bhejne wale ka udhaar kam hua (+)
            add(net, names, payment.getFromUser().getId(), payment.getFromUser().getName(), payment.getAmount());
            // lene wale ko mil gaya (-)
            add(net, names, payment.getToUser().getId(), payment.getToUser().getName(), payment.getAmount().negate());
        }

        // Step 2: response banao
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

    /** Ek user ke balance me amount jodta hai (naya user ho to entry bana deta hai) */
    private void add(Map<Long, BigDecimal> net, Map<Long, String> names, Long userId, String name, BigDecimal amount) {
        BigDecimal current = net.getOrDefault(userId, BigDecimal.ZERO);
        net.put(userId, current.add(amount));
        names.putIfAbsent(userId, name);
    }

    /**
     * Greedy settle-up:
     * - jisko dena hai (negative balance) = debtor
     * - jisko lena hai (positive balance) = creditor
     * - sabse bada debtor + sabse bada creditor ko milao, jitna chhota amount utna transfer karo,
     *   phir dono ke balance kam karo. Jab tak koi bacha hai, repeat.
     *
     * Ye hamesha kaam karta hai kyunki saare balances ka sum 0 hota hai,
     * aur transfers ki sankhya (n-1) ya usse kam rehti hai.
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

        // Bada amount pehle (descending)
        Comparator<MemberBalanceDto> byAmountDesc = (a, b) -> b.net.compareTo(a.net);
        debtors.sort(byAmountDesc);
        creditors.sort(byAmountDesc);

        List<SettlementDto> settlements = new ArrayList<>();
        int d = 0;
        int c = 0;

        while (d < debtors.size() && c < creditors.size()) {
            MemberBalanceDto debtor = debtors.get(d);
            MemberBalanceDto creditor = creditors.get(c);

            // jitna chhota amount, utna transfer karo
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
