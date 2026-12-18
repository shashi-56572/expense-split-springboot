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
 * @RestControllerAdvice catches the exceptions of the whole app in one place.
 * No try-catch in every controller, and the frontend always gets
 * a clean JSON body: { "message": "..." }
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    // Our own exception (404, 400, 409 etc.)
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(Collections.singletonMap("message", ex.getMessage()));
    }

    // When the frontend sends broken JSON (for example "abc" as amount)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleBadJson(HttpMessageNotReadableException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Collections.singletonMap("message", "JSON galat hai ya koi field ka type galat hai"));
    }

    // Any other unexpected error
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> handleOther(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Collections.singletonMap("message", "Server error: " + ex.getMessage()));
    }
}
