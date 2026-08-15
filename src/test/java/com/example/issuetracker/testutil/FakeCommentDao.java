package com.example.issuetracker.testutil;

import com.example.issuetracker.dao.CommentDao;
import com.example.issuetracker.model.Comment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/** Simple in-memory {@link CommentDao} fake for service-layer unit tests. */
public class FakeCommentDao implements CommentDao {

    private final Map<Long, Comment> comments = new LinkedHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Comment create(Comment comment) {
        long id = nextId.getAndIncrement();
        comment.setId(id);
        comments.put(id, comment);
        return comment;
    }

    @Override
    public Optional<Comment> findById(Long id) {
        return Optional.ofNullable(comments.get(id));
    }

    @Override
    public List<Comment> findAll() {
        return new ArrayList<>(comments.values());
    }

    @Override
    public List<Comment> findByIssue(long issueId) {
        List<Comment> result = new ArrayList<>();
        for (Comment comment : comments.values()) {
            if (comment.getIssueId() == issueId) {
                result.add(comment);
            }
        }
        return result;
    }

    @Override
    public void update(Comment comment) {
        throw new UnsupportedOperationException("comments are immutable once posted");
    }
}
