package com.shashi.expensesplit.dto;

/**
 * Login/register ki request aur response classes.
 */
public class AuthDtos {

    /** POST /api/auth/register ka body */
    public static class RegisterRequest {
        public String name;
        public String email;
        public String password;
    }

    /** POST /api/auth/login ka body */
    public static class LoginRequest {
        public String email;
        public String password;
    }

    /** Login/register ka response: token + user ki info */
    public static class AuthResponse {
        public String token;
        public UserDto user;

        public AuthResponse(String token, UserDto user) {
            this.token = token;
            this.user = user;
        }
    }
}
