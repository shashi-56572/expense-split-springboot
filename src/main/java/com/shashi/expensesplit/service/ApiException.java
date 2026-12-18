package com.shashi.expensesplit.service;

import org.springframework.http.HttpStatus;

/**
 * Apni khud ki exception. Jab bhi kuch galat ho (user nahi mila, amount galat hai),
 * hum isse throw karte hain aur GlobalExceptionHandler use saaf JSON message me badal deta hai.
 * RuntimeException extend kiya hai taaki try-catch likhne ki zaroorat na pade.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
