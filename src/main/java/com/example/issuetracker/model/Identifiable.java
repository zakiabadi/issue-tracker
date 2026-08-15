package com.example.issuetracker.model;

/** Contract for any entity that has a database-assigned identity. */
public interface Identifiable {

    Long getId();

    void setId(Long id);
}
