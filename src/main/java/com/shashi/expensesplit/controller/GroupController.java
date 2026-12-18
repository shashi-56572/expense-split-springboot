package com.shashi.expensesplit.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.dto.ExpenseDto;
import com.shashi.expensesplit.dto.GroupBalanceDto;
import com.shashi.expensesplit.dto.GroupDto;
import com.shashi.expensesplit.dto.Requests.AddExpenseRequest;
import com.shashi.expensesplit.dto.Requests.AddMemberRequest;
import com.shashi.expensesplit.dto.Requests.CreateGroupRequest;
import com.shashi.expensesplit.model.Expense;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.Payment;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.ExpenseRepository;
import com.shashi.expensesplit.repository.GroupRepository;
import com.shashi.expensesplit.repository.PaymentRepository;
import com.shashi.expensesplit.repository.UserRepository;
import com.shashi.expensesplit.security.GroupGuard;
import com.shashi.expensesplit.security.SecurityUtils;
import com.shashi.expensesplit.service.ApiException;
import com.shashi.expensesplit.service.BalanceService;
import com.shashi.expensesplit.service.ExpenseService;

/**
 * Group ke endpoints:
 *  GET    /api/groups                   -> mere groups
 *  POST   /api/groups                   -> naya group (banane wala khud member ban jata hai)
 *  POST   /api/groups/{id}/members      -> member add karo
 *  GET    /api/groups/{id}/expenses     -> group ke kharch
 *  POST   /api/groups/{id}/expenses     -> naya kharch
 *  GET    /api/groups/{id}/balances     -> kaun kisko kitna de
 *
 * Har endpoint group ka member hone par hi chalta hai (GroupGuard).
 */
@RestController
@RequestMapping("/api/groups")
public class GroupController {

    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final ExpenseRepository expenseRepository;
    private final PaymentRepository paymentRepository;
    private final ExpenseService expenseService;
    private final BalanceService balanceService;
    private final GroupGuard groupGuard;

    public GroupController(GroupRepository groupRepository,
                           UserRepository userRepository,
                           ExpenseRepository expenseRepository,
                           PaymentRepository paymentRepository,
                           ExpenseService expenseService,
                           BalanceService balanceService,
                           GroupGuard groupGuard) {
        this.groupRepository = groupRepository;
        this.userRepository = userRepository;
        this.expenseRepository = expenseRepository;
        this.paymentRepository = paymentRepository;
        this.expenseService = expenseService;
        this.balanceService = balanceService;
        this.groupGuard = groupGuard;
    }

    /** Sirf apne groups */
    @GetMapping
    public List<GroupDto> listGroups() {
        User me = SecurityUtils.currentUser();
        return groupRepository.findByMembers_IdOrderByIdDesc(me.getId())
                .stream()
                .map(GroupDto::from)
                .collect(Collectors.toList());
    }

    /** Naya group: banane wala automatically pehla member hota hai */
    @PostMapping
    public ResponseEntity<GroupDto> createGroup(@RequestBody CreateGroupRequest request) {
        if (request.name == null || request.name.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Group ka naam khali nahi ho sakta");
        }

        User me = SecurityUtils.currentUser();
        Group group = new Group(request.name.trim());
        group.addMember(me);          // warna banane wala khud apna group na dekh paata

        Group saved = groupRepository.save(group);
        return ResponseEntity.status(HttpStatus.CREATED).body(GroupDto.from(saved));
    }

    /** Group me member add karo (sirf existing member hi kar sakta hai) */
    @PostMapping("/{groupId}/members")
    public GroupDto addMember(@PathVariable Long groupId, @RequestBody AddMemberRequest request) {
        Group group = groupGuard.loadForMember(groupId);

        if (request.userId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "userId chahiye");
        }
        User user = userRepository.findById(request.userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User nahi mila (id " + request.userId + ")"));

        group.addMember(user);
        return GroupDto.from(groupRepository.save(group));
    }

    @GetMapping("/{groupId}/expenses")
    public List<ExpenseDto> listExpenses(@PathVariable Long groupId) {
        groupGuard.loadForMember(groupId);
        return expenseRepository.findByGroupIdOrderBySpentOnDescIdDesc(groupId)
                .stream()
                .map(ExpenseDto::from)
                .collect(Collectors.toList());
    }

    @PostMapping("/{groupId}/expenses")
    public ResponseEntity<ExpenseDto> addExpense(@PathVariable Long groupId,
                                                 @RequestBody AddExpenseRequest request) {
        groupGuard.loadForMember(groupId);
        Expense saved = expenseService.addExpense(groupId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ExpenseDto.from(saved));
    }

    /** Balance + settle-up plan (PAID payments bhi count hote hain) */
    @GetMapping("/{groupId}/balances")
    public GroupBalanceDto balances(@PathVariable Long groupId) {
        Group group = groupGuard.loadForMember(groupId);
        List<Expense> expenses = expenseRepository.findByGroupIdOrderBySpentOnDescIdDesc(groupId);
        List<Payment> payments = paymentRepository.findByGroupIdAndStatus(groupId, Payment.STATUS_PAID);
        return balanceService.calculate(group, expenses, payments);
    }
}
