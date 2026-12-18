package com.shashi.expensesplit.controller;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.dto.UserDto;
import com.shashi.expensesplit.repository.UserRepository;

/**
 * GET /api/users -> list of all users.
 *
 * There is no separate endpoint to create a user: an account is created by
 * /api/auth/register, because an account needs a password as well.
 *
 * Note: this list is only available to a logged in user (/api/** is protected in SecurityConfig).
 * A real app would limit it to people you already share a group with.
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
                .map(UserDto::from)          // turn each User into a UserDto
                .collect(Collectors.toList());
    }
}
