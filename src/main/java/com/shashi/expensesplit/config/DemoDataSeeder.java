package com.shashi.expensesplit.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.shashi.expensesplit.dto.Requests.AddExpenseRequest;
import com.shashi.expensesplit.model.Group;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.GroupRepository;
import com.shashi.expensesplit.repository.UserRepository;
import com.shashi.expensesplit.service.ExpenseService;

/**
 * CommandLineRunner = a class that runs once, as soon as the app starts.
 * It inserts demo data so the app shows something on first open (not an empty screen).
 *
 * Demo logins (same password for all: password123)
 *   shashi@example.com / password123
 *   rahul@example.com  / password123
 *   priya@example.com  / password123
 *
 * Set app.seed-demo-data=false in application.properties to turn this off.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final ExpenseService expenseService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed-demo-data:true}")
    private boolean seedDemoData;

    public DemoDataSeeder(UserRepository userRepository,
                          GroupRepository groupRepository,
                          ExpenseService expenseService,
                          PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.groupRepository = groupRepository;
        this.expenseService = expenseService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        // Skip if data already exists, otherwise every restart would create duplicates
        if (!seedDemoData || userRepository.count() > 0) {
            return;
        }

        String hash = passwordEncoder.encode("password123");

        User shashi = userRepository.save(new User("Shashi", "shashi@example.com", hash));
        User rahul = userRepository.save(new User("Rahul", "rahul@example.com", hash));
        User priya = userRepository.save(new User("Priya", "priya@example.com", hash));

        Group flat = new Group("Flat 302");
        flat.addMember(shashi);
        flat.addMember(rahul);
        flat.addMember(priya);
        groupRepository.save(flat);

        // Three demo expenses
        addExpense(flat.getId(), "Pizza night", "1250.00", shashi.getId(),
                Arrays.asList(shashi.getId(), rahul.getId(), priya.getId()), LocalDate.now().minusDays(3));

        addExpense(flat.getId(), "Electricity bill", "2100.00", rahul.getId(),
                Arrays.asList(shashi.getId(), rahul.getId(), priya.getId()), LocalDate.now().minusDays(2));

        addExpense(flat.getId(), "Cab to office", "420.00", priya.getId(),
                Arrays.asList(priya.getId(), shashi.getId()), LocalDate.now().minusDays(1));
    }

    private void addExpense(Long groupId, String description, String amount, Long paidBy,
                            List<Long> participants, LocalDate spentOn) {
        AddExpenseRequest request = new AddExpenseRequest();
        request.description = description;
        request.amount = new BigDecimal(amount);
        request.paidByUserId = paidBy;
        request.participantIds = participants;
        request.spentOn = spentOn;
        expenseService.addExpense(groupId, request);
    }
}
