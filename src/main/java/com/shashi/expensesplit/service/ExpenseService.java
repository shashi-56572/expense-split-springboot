package com.shashi.expensesplit.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.shashi.expensesplit.dto.Requests.AddExpenseRequest;
import com.shashi.expensesplit.model.Expense;
import com.shashi.expensesplit.model.ExpenseShare;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.ExpenseRepository;
import com.shashi.expensesplit.repository.GroupRepository;
import com.shashi.expensesplit.repository.UserRepository;

/**
 * ExpenseService = business logic yahan rehta hai, controller me nahi.
 * Controller sirf HTTP (request/response) dekhta hai, "kaam" ye class karti hai.
 */
@Service
public class ExpenseService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;

    /**
     * Constructor injection: Spring teeno repository khud bana kar de deta hai.
     * Ye field injection (@Autowired field par) se better hai kyunki class ko test karna aasan rehta hai.
     */
    public ExpenseService(GroupRepository groupRepository,
                          UserRepository userRepository,
                          ExpenseRepository expenseRepository) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
    }

    /**
     * Naya expense add karta hai aur usko participants me barabar (equally) baant deta hai.
     * @Transactional matlab: ya to poora kaam save hoga, ya kuch bhi nahi (all-or-nothing).
     */
    @Transactional
    public Expense addExpense(Long groupId, AddExpenseRequest request) {
        // 1. Group dhundo
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group nahi mila (id " + groupId + ")"));

        // 2. Input check karo (validation)
        if (request.description == null || request.description.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Description khali nahi ho sakta");
        }
        if (request.amount == null || request.amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amount 0 se bada hona chahiye");
        }
        if (request.paidByUserId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "paidByUserId chahiye (kisne paisa diya)");
        }
        if (request.participantIds == null || request.participantIds.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Kam se kam ek participant chahiye");
        }

        // 3. Kisne paisa diya, wo user dhundo
        User paidBy = userRepository.findById(request.paidByUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Paid by user nahi mila"));

        // 4. Participants dhundo. LinkedHashSet duplicate id hata deta hai
        //    (agar frontend same user do baar bhej de to hissa galat na bane).
        Set<Long> uniqueIds = new LinkedHashSet<>(request.participantIds);
        List<User> participants = new ArrayList<>();
        for (Long userId : uniqueIds) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Participant nahi mila (id " + userId + ")"));
            // Member hai ya nahi - id se check karte hain (object compare se safe hai)
            boolean isMember = group.getMembers().stream()
                    .anyMatch(m -> m.getId().equals(user.getId()));
            if (!isMember) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        user.getName() + " is group ka member nahi hai");
            }
            participants.add(user);
        }

        // 5. Expense banao
        LocalDate spentOn = request.spentOn != null ? request.spentOn : LocalDate.now();
        Expense expense = new Expense(group, paidBy, request.description.trim(), request.amount, spentOn);

        // 6. Paisa barabar baanto
        List<BigDecimal> parts = splitEqually(request.amount, participants.size());
        for (int i = 0; i < participants.size(); i++) {
            expense.addShare(new ExpenseShare(participants.get(i), parts.get(i)));
        }

        // 7. Save karo (shares cascade se khud save ho jayenge)
        return expenseRepository.save(expense);
    }

    /**
     * Amount ko n logon me barabar baantta hai, bina ek paisa idhar-udhar kiye.
     * Example: 100 ko 3 me -> 33.33, 33.33, 33.34
     * (aakhri wale ko bacha hua paisa de dete hain, taaki total exact 100 rahe)
     *
     * RoundingMode.DOWN isliye ki har hissa 33.33 aaye aur bacha hua 0.01 alag se mile.
     */
    public static List<BigDecimal> splitEqually(BigDecimal amount, int people) {
        List<BigDecimal> parts = new ArrayList<>();
        if (people <= 0) {
            return parts;
        }
        BigDecimal base = amount.divide(BigDecimal.valueOf(people), 2, RoundingMode.DOWN);
        BigDecimal remainder = amount.subtract(base.multiply(BigDecimal.valueOf(people)));

        for (int i = 0; i < people; i++) {
            BigDecimal part = base;
            if (i == 0) {
                // pehle participant ko bacha hua paisa (0.01 - 0.03) mil jata hai
                part = part.add(remainder);
            }
            parts.add(part);
        }
        return parts;
    }
}
