package com.dkezara.starter.error;

import java.time.Duration;
import org.springframework.http.HttpStatus;

public class TooManyAttemptsException extends ApiException {

    private final long secondsToWait;

    public TooManyAttemptsException(Duration wait) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Try again later.");
        this.secondsToWait = Math.max(1, wait.toSeconds());
    }

    long getSecondsToWait() { return secondsToWait; }
}
