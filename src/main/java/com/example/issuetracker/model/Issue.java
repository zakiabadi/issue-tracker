package com.example.issuetracker.model;

import java.time.LocalDateTime;
import java.util.Objects;

/** A single bug report or task, moving through a simple open &rarr; in-progress &rarr; resolved &rarr; closed lifecycle. */
public class Issue extends AbstractEntity {

    private String title;
    private String description;
    private IssueStatus status;
    private final IssuePriority priority;
    private final String reportedBy;
    private String assignedTo;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Issue(String title, String description, IssuePriority priority, String reportedBy) {
        super();
        this.title = requireNonBlank(title, "title");
        this.description = description;
        this.priority = Objects.requireNonNull(priority, "priority must not be null");
        this.reportedBy = requireNonBlank(reportedBy, "reportedBy");
        this.status = IssueStatus.OPEN;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public Issue(Long id, String title, String description, IssueStatus status, IssuePriority priority,
            String reportedBy, String assignedTo, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this(title, description, priority, reportedBy);
        this.id = id;
        this.status = status;
        this.assignedTo = assignedTo;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public IssueStatus getStatus() {
        return status;
    }

    public IssuePriority getPriority() {
        return priority;
    }

    public String getReportedBy() {
        return reportedBy;
    }

    public String getAssignedTo() {
        return assignedTo;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setStatus(IssueStatus status) {
        this.status = Objects.requireNonNull(status, "status must not be null");
        touch();
    }

    public void setAssignedTo(String assignedTo) {
        this.assignedTo = assignedTo;
        touch();
    }

    private void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    private static String requireNonBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    @Override
    public String toString() {
        return "Issue{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", status=" + status +
                ", priority=" + priority +
                ", assignedTo='" + assignedTo + '\'' +
                '}';
    }
}
