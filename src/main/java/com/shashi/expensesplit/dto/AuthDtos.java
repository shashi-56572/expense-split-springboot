package com.shashi.expensesplit.dto;

/**
 * Request and response classes for login/register.
 */
public class AuthDtos {

    /** Body of POST /api/auth/register */
    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
    }

    /** Body of POST /api/auth/login */
    public static class LoginRequest {
        public String email;
        public String password;
    }

    /** Response of login/register: the token + user info */
    public static class AuthResponse {
        public String token;
        public UserDto user;

        public AuthResponse(String token, UserDto user) {
            this.token = token;
            this.user = user;
        }
    }
}
