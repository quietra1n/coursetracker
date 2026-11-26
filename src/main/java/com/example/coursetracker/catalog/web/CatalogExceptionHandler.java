package com.example.coursetracker.catalog.web;

import com.example.coursetracker.common.ApiError;
import com.example.coursetracker.common.ServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Все ошибки внутреннего API catalog — JSON. Никакого Whitelabel HTML. */
@RestControllerAdvice
public class CatalogExceptionHandler {

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ApiError> invalid(IllegalStateException e) {
        return ResponseEntity.badRequest().body(new ApiError("invalid_request", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiError> badArgument(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(new ApiError("invalid_request", e.getMessage()));
    }

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<ApiError> upstream(ServiceException e) {
        HttpStatus status = e.status() >= 400 && e.status() <= 599
                ? HttpStatus.valueOf(e.status()) : HttpStatus.BAD_GATEWAY;
        return ResponseEntity.status(status).body(new ApiError("upstream_error", e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("internal_error", String.valueOf(e.getMessage())));
    }
}
