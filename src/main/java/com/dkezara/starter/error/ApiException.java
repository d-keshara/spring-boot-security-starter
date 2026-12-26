package com.dkezara.starter.error;

import org.springframework.http.HttpStatus;

/** An expected problem. Its message is shown to the caller, so keep secrets out of it. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() { return status; }
}
