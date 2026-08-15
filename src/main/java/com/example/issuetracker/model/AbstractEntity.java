package com.example.issuetracker.model;

import java.util.Objects;

/** Shared id/equals/hashCode behaviour for every domain entity. */
public abstract class AbstractEntity implements Identifiable {

    protected Long id;

    @Override
    public Long getId() {
        return id;
    }

    @Override
    public void setId(Long id) {
        this.id = id;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbstractEntity)) {
            return false;
        }
        AbstractEntity other = (AbstractEntity) o;
        return id != null && id.equals(other.id) && getClass() == other.getClass();
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass(), id);
    }
}
