package com.example.coursetracker.gateway.web;

import com.example.coursetracker.common.ApiError;
import com.example.coursetracker.common.ServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Любая ошибка API — JSON с human-readable message, никогда Whitelabel HTML. */
@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(GatewayException.class)
    public ResponseEntity<ApiError> gateway(GatewayException e) {
        return ResponseEntity.status(e.status())
                .body(new ApiError("invalid_request", e.getMessage()));
    }

    @ExceptionHandler(ServiceException.class)
    public ResponseEntity<ApiError> upstream(ServiceException e) {
        HttpStatus status = e.status() >= 400 && e.status() <= 599
                ? HttpStatus.valueOf(e.status()) : HttpStatus.BAD_GATEWAY;
        return ResponseEntity.status(status).body(new ApiError("upstream_error", e.getMessage()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> badJson(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest()
                .body(new ApiError("invalid_request", "Некорректный JSON запроса: " + e.getMostSpecificCause().getMessage()));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ApiError("internal_error", String.valueOf(e.getMessage())));
    }
}
