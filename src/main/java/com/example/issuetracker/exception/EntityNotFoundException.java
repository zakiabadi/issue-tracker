package com.example.issuetracker.exception;

/** Checked exception raised when a lookup by id finds nothing - a condition the caller is expected to handle. */
public class EntityNotFoundException extends Exception {

    public EntityNotFoundException(String entityName, long id) {
        super(entityName + " with id=" + id + " was not found");
    }
}
