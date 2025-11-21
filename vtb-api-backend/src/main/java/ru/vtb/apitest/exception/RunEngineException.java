package ru.vtb.apitest.exception;

import lombok.Getter;

@Getter
public class RunEngineException extends RuntimeException {

    public enum Status {
        RUN_NOT_FOUND,
        ALREADY_RUNNING,
        CANNOT_PAUSE,
        CANNOT_RESUME,
        EXECUTION_FAILED
    }

    private final Status status;

    public RunEngineException(String message, Status status) {
        super(message);
        this.status = status;
    }

    public RunEngineException(String message, Status status, Throwable cause) {
        super(message, cause);
        this.status = status;
    }
}
