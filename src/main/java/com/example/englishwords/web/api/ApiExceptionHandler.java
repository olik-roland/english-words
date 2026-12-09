package com.example.englishwords.web.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Turns errors into JSON {@code {message, goTo}} so the Vue app can show them. */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(GameLockedException.class)
    public ResponseEntity<Dto.Message> locked(GameLockedException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new Dto.Message(e.getMessage(), e.getGoTo()));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Dto.Message> status(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Dto.Message.of(e.getReason()));
    }
}
