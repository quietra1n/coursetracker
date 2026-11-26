package com.example.coursetracker.common;

/** Ошибка вызова другого сервиса: текст и код доставляются до UI без Whitelabel-страницы. */
public class ServiceException extends RuntimeException {
    private final int status;
    private final String error;

    public ServiceException(int status, String message) {
        this(status, "upstream_error", message);
    }

    public ServiceException(int status, String error, String message) {
        super(message);
        this.status = status;
        this.error = error == null || error.isBlank() ? "upstream_error" : error;
    }

    public int status() {
        return status;
    }

    /** Код ошибки исходного сервиса, например invalid_request. */
    public String error() {
        return error;
    }
}
