package com.shashi.expensesplit.controller;

import java.util.Collections;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.shashi.expensesplit.service.ApiException;

/**
 * @RestControllerAdvice = poore app ke exceptions ek jagah pakadta hai.
 * Isse har controller me try-catch likhne ki zaroorat nahi padti,
 * aur frontend ko hamesha ek saaf JSON milta hai: { "message": "..." }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Hamari khud ki exception (404, 400, 409 etc.)
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Collections.singletonMap("message", ex.getMessage()));
    }

    // Jab frontend galat JSON bhejta hai (jaise amount me "abc")
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleBadJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Collections.singletonMap("message", "JSON galat hai ya koi field ka type galat hai"));
    }

    // Baaki koi bhi unexpected error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOther(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Collections.singletonMap("message", "Server error: " + ex.getMessage()));
    }
}
