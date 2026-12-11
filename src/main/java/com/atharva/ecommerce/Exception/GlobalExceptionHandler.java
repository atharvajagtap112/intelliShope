package com.atharva.ecommerce.Exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("error", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.UNAUTHORIZED);
    }

    // Hugging Face Space asleep / waking up -> read timeout. Was a bare 500.
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, String>> handleUpstreamDown(ResourceAccessException ex) {
        return new ResponseEntity<>(
                Map.of("error", "Image search is waking up, please try again in a minute."),
                HttpStatus.SERVICE_UNAVAILABLE);
    }
}