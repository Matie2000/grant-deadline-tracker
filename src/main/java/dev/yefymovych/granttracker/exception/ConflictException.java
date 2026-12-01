package dev.yefymovych.granttracker.exception;

/**
 * Thrown when a request is well-formed but not allowed in the current state of the data,
 * for example an illegal status transition. Mapped to HTTP 409.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
