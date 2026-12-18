package com.shashi.expensesplit.service;

import org.springframework.http.HttpStatus;

/**
 * Our own exception. Whenever something is wrong (user not found, bad amount)
 * we throw this, and GlobalExceptionHandler turns it into a clean JSON message.
 * It extends RuntimeException so we do not have to declare try-catch everywhere.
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
