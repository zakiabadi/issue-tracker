package com.example.issuetracker.dao;

import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssueStatus;

import java.util.List;

/** Persistence operations for {@link Issue}, beyond the generic CRUD set. */
public interface IssueDao extends Dao<Issue, Long> {

    List<Issue> findByStatus(IssueStatus status);
}
