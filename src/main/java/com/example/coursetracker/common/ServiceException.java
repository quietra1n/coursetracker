package com.example.coursetracker.common;

/** Ошибка вызова другого сервиса: текст доставляется до UI без Whitelabel-страницы. */
public class ServiceException extends RuntimeException {
    private final int status;

    public ServiceException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
