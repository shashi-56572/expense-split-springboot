package com.shashi.expensesplit.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.shashi.expensesplit.dto.AuthDtos.AuthResponse;
import com.shashi.expensesplit.dto.AuthDtos.LoginRequest;
import com.shashi.expensesplit.dto.AuthDtos.RegisterRequest;
import com.shashi.expensesplit.dto.UserDto;
import com.shashi.expensesplit.model.User;
import com.shashi.expensesplit.repository.UserRepository;
import com.shashi.expensesplit.security.JwtService;
import com.shashi.expensesplit.security.SecurityUtils;
import com.shashi.expensesplit.service.ApiException;

/**
 * Login / register controller. These endpoints work without a token
 * (/api/auth/** is permitAll in SecurityConfig); asking for a token in order
 * to get a token would be circular.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    /** POST /api/auth/register -> new account + token */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        if (request.name == null || request.name.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Name cannot be empty");
        }
        if (request.email == null || !request.email.contains("@")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid email");
        }
        if (request.password == null || request.password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must be at least 6 characters");
        }

        String email = request.email.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "This email is already registered, please log in");
        }

        // Only the hash of the password is stored, never the password itself
        String hash = passwordEncoder.encode(request.password);
        User saved = userRepository.save(new User(request.name.trim(), email, hash));

        String token = jwtService.generateToken(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(token, UserDto.from(saved)));
    }

    /** POST /api/auth/login -> check email + password, then return a token */
    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        if (request.email == null || request.password == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email and password are both required");
        }

        User user = userRepository.findByEmail(request.email.trim().toLowerCase())
                // Security note: this message is vague on purpose. We never say
                // whether the email or the password was wrong, otherwise an attacker
                // could find out which emails are registered.
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect"));

        // matches() hashes the raw password and compares (BCrypt handles the salt itself)
        if (!passwordEncoder.matches(request.password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
        }

        return new AuthResponse(jwtService.generateToken(user), UserDto.from(user));
    }

    /** GET /api/auth/me -> who is logged in right now (the frontend checks this on reload) */
    @GetMapping("/me")
    public UserDto me() {
        return UserDto.from(SecurityUtils.currentUser());
    }
}
