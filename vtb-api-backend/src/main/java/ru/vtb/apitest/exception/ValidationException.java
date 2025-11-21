package ru.vtb.apitest.exception;

import lombok.Getter;

@Getter
public class ValidationException extends RuntimeException {

    public enum Status {
        SCHEMA_MISMATCH,
        STATUS_CODE_MISMATCH,
        RESPONSE_MISMATCH,
        INVALID_RULES
    }

    private final Status status;

    public ValidationException(String message, Status status) {
        super(message);
        this.status = status;
    }
}
