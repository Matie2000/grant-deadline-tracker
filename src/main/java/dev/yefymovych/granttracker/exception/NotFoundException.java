package dev.yefymovych.granttracker.exception;

/** Thrown when an entity with the requested id does not exist. Mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
