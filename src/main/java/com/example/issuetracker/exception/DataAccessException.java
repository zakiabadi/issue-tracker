package com.example.issuetracker.exception;

/** Unchecked wrapper around persistence failures (e.g. a wrapped {@link java.sql.SQLException}). */
public class DataAccessException extends RuntimeException {

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
