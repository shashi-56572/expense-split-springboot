package com.shashi.expensesplit.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.dto.UserDto;
import com.shashi.expensesplit.repository.UserRepository;

/**
 * GET /api/users -> saare users ki list.
 *
 * Naya user banane ke liye alag endpoint nahi hai: user account banta hai
 * /api/auth/register se, kyunki account ke saath password bhi chahiye hota hai.
 *
 * Note: ye list sirf logged-in user ko milti hai (SecurityConfig me /api/** protected hai).
 * Real app me aap isko sirf "jinke saath group share hai" tak limit karoge.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping
    public List<UserDto> listUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserDto::from)          // har User ko UserDto me badlo
                .collect(Collectors.toList());
    }
}
