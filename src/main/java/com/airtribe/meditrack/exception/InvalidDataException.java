package com.airtribe.meditrack.exception;

/** Raised when incoming domain data fails validation. */
public class InvalidDataException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public InvalidDataException(String message) { super(message); }
    public InvalidDataException(String message, Throwable cause) { super(message, cause); }
}
