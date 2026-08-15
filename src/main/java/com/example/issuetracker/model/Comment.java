package com.example.issuetracker.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** A single comment left on an {@link Issue} - the running discussion/history for that issue. */
public class Comment extends AbstractEntity {

    private final long issueId;
    private final String author;
    private final String body;
    private LocalDateTime createdAt;

    public Comment(long issueId, String author, String body) {
        super();
        if (author == null || author.isBlank()) {
            throw new IllegalArgumentException("author must not be blank");
        }
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("body must not be blank");
        }
        this.issueId = issueId;
        this.author = author;
        this.body = body;
        this.createdAt = LocalDateTime.now();
    }

    public Comment(Long id, long issueId, String author, String body, LocalDateTime createdAt) {
        this(issueId, author, body);
        this.id = id;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public long getIssueId() {
        return issueId;
    }

    public String getAuthor() {
        return author;
    }

    public String getBody() {
        return body;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public String toString() {
        return "Comment{" +
                "id=" + id +
                ", issueId=" + issueId +
                ", author='" + author + '\'' +
                '}';
    }
}
