package com.example.issuetracker.dao;

import com.example.issuetracker.model.Comment;

import java.util.List;

/** Persistence operations for {@link Comment}, beyond the generic CRUD set. */
public interface CommentDao extends Dao<Comment, Long> {

    List<Comment> findByIssue(long issueId);
}
