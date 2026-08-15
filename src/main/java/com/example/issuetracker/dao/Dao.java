package com.example.issuetracker.dao;

import java.util.List;
import java.util.Optional;

/** Generic CRUD contract implemented by every DAO in the system. */
public interface Dao<T, ID> {

    T create(T entity);

    Optional<T> findById(ID id);

    List<T> findAll();

    void update(T entity);
}
