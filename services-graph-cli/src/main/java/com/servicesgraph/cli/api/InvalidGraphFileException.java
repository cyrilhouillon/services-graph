package com.servicesgraph.cli.api;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Exception thrown when the graph file exists but cannot be parsed.
 *
 * <p>This exception is thrown when the graph JSON file is malformed or
 * cannot be read due to I/O errors.</p>
 */
@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class InvalidGraphFileException extends RuntimeException {

    /**
     * Creates a new InvalidGraphFileException with the specified message.
     *
     * @param message the error message
     */
    public InvalidGraphFileException(String message) {
        super(message);
    }

    /**
     * Creates a new InvalidGraphFileException with the specified message and cause.
     *
     * @param message the error message
     * @param cause   the underlying cause
     */
    public InvalidGraphFileException(String message, Throwable cause) {
        super(message, cause);
    }
}
