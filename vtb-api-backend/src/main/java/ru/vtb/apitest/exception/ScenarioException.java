package ru.vtb.apitest.exception;

import lombok.Getter;

@Getter
public class ScenarioException extends RuntimeException {

    public enum Status {
        NOT_FOUND,
        INVALID_FLOW_CONFIG,
        EXECUTION_ERROR,
        VALIDATION_FAILED
    }

    private final Status status;

    public ScenarioException(String message, Status status) {
        super(message);
        this.status = status;
    }

    public ScenarioException(String message, Status status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }
}
