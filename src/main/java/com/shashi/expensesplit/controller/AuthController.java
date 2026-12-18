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
 * Login / register ka controller. Ye endpoints bina token ke khulte hain
 * (SecurityConfig me /api/auth/** permitAll hai), warna token lene ke liye
 * token maangna padega - jo circular ho jata.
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

    /** POST /api/auth/register -> naya account + token */
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request) {
        if (request.name == null || request.name.trim().isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Naam khali nahi ho sakta");
        }
        if (request.email == null || !request.email.contains("@")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Sahi email daalo");
        }
        if (request.password == null || request.password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password kam se kam 6 characters ka hona chahiye");
        }

        String email = request.email.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ye email pehle se registered hai, login karo");
        }

        // Password ka sirf hash save hota hai, password nahi
        String hash = passwordEncoder.encode(request.password);
        User saved = userRepository.save(new User(request.name.trim(), email, hash));

        String token = jwtService.generateToken(saved);
        return ResponseEntity.status(HttpStatus.CREATED).body(new AuthResponse(token, UserDto.from(saved)));
    }

    /** POST /api/auth/login -> email + password check, phir token */
    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest request) {
        if (request.email == null || request.password == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Email aur password dono chahiye");
        }

        User user = userRepository.findByEmail(request.email.trim().toLowerCase())
                // Security note: ye message jaan-boojh kar vague hai - hum nahi batate
                // ki email galat hai ya password, warna attacker ko pata chal jayega
                // ki kaun sa email registered hai.
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email ya password galat hai"));

        // matches() hash banakar compare karta hai (BCrypt khud salt handle karta hai)
        if (!passwordEncoder.matches(request.password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email ya password galat hai");
        }

        return new AuthResponse(jwtService.generateToken(user), UserDto.from(user));
    }

    /** GET /api/auth/me -> abhi kaun logged in hai (frontend page reload par isse check karta hai) */
    @GetMapping("/me")
    public UserDto me() {
        return UserDto.from(SecurityUtils.currentUser());
    }
}
