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
 * ExpenseService = the business logic lives here, not in the controller.
 * The controller only deals with HTTP (request/response); this class does the work.
 */
@Service
public class ExpenseService {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;

    /**
     * Constructor injection: Spring creates all three repositories and passes them in.
     * Better than field injection (@Autowired on a field) because the class is easier to test.
     */
    public ExpenseService(GroupRepository groupRepository,
                          UserRepository userRepository,
                          ExpenseRepository expenseRepository) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
    }

    /**
     * Adds a new expense and splits it equally between the participants.
     * @Transactional means: either the whole thing is saved, or nothing is (all-or-nothing).
     */
    @Transactional
    public Expense addExpense(Long groupId, AddExpenseRequest request) {
        // 1. Find the group
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Group not found (id " + groupId + ")"));

        // 2. Check the input (validation)
        if (request.description == null || request.description.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Description cannot be empty");
        }
        if (request.amount == null || request.amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Amount must be greater than 0");
        }
        if (request.paidByUserId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "paidByUserId is required (who paid)");
        }
        if (request.participantIds == null || request.participantIds.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "At least one participant is required");
        }

        // 3. Find the user who paid
        User paidBy = userRepository.findById(request.paidByUserId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "The paying user was not found"));

        // 4. Find the participants. LinkedHashSet removes duplicate ids
        //    (so a user sent twice does not get a wrong share).
        Set<Long> uniqueIds = new LinkedHashSet<>(request.participantIds);
        List<User> participants = new ArrayList<>();
        for (Long userId : uniqueIds) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Participant not found (id " + userId + ")"));
            // Is this user a member - checked by id (safer than comparing objects)
            boolean isMember = group.getMembers().stream()
                    .anyMatch(m -> m.getId().equals(user.getId()));
            if (!isMember) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        user.getName() + " is not a member of this group");
            }
            participants.add(user);
        }

        // 5. Build the expense
        LocalDate spentOn = request.spentOn != null ? request.spentOn : LocalDate.now();
        Expense expense = new Expense(group, paidBy, request.description.trim(), request.amount, spentOn);

        // 6. Split the money equally
        List<BigDecimal> parts = splitEqually(request.amount, participants.size());
        for (int i = 0; i < participants.size(); i++) {
            expense.addShare(new ExpenseShare(participants.get(i), parts.get(i)));
        }

        // 7. Save (the shares are saved through cascade)
        return expenseRepository.save(expense);
    }

    /**
     * Splits an amount equally between n people, without losing a single rupee.
     * Example: 100 between 3 -> 33.33, 33.33, 33.34
     * (the leftover 1 paisa goes to one person, so the total stays exactly 100)
     *
     * RoundingMode.DOWN so every share is 33.33 and the remaining 0.01 is handled separately.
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
                // the first participant takes the leftover (0.01 - 0.03)
                part = part.add(remainder);
            }
            parts.add(part);
        }
        return parts;
    }
}
