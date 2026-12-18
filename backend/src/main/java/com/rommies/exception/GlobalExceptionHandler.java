package com.rommies.exception;

import com.rommies.dto.ApiErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ListerNotVerifiedException.class)
    public ResponseEntity<ApiErrorResponse> handleListerNotVerified(ListerNotVerifiedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ApiErrorResponse(ListerNotVerifiedException.ERROR_CODE, ex.getMessage()));
    }
}
