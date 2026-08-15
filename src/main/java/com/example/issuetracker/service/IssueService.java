package com.example.issuetracker.service;

import com.example.issuetracker.dao.CommentDao;
import com.example.issuetracker.dao.IssueDao;
import com.example.issuetracker.exception.EntityNotFoundException;
import com.example.issuetracker.model.Comment;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.model.IssueStatus;

import java.util.List;

/**
 * Business rules for the issue lifecycle: report, assign, move through status, comment.
 *
 * <p>The one rule enforced here: an issue can't move to {@link IssueStatus#IN_PROGRESS} until
 * someone is assigned to it - mirrors how a real tracker works (nobody's "working on" an
 * unassigned ticket) and gives the state machine exactly one thing worth testing carefully.
 */
public class IssueService {

    private final IssueDao issueDao;
    private final CommentDao commentDao;

    public IssueService(IssueDao issueDao, CommentDao commentDao) {
        this.issueDao = issueDao;
        this.commentDao = commentDao;
    }

    public Issue createIssue(String title, String description, IssuePriority priority, String reportedBy) {
        return issueDao.create(new Issue(title, description, priority, reportedBy));
    }

    public Issue getIssue(long id) throws EntityNotFoundException {
        return issueDao.findById(id).orElseThrow(() -> new EntityNotFoundException("Issue", id));
    }

    public Issue assignIssue(long id, String assignee) throws EntityNotFoundException {
        Issue issue = getIssue(id);
        issue.setAssignedTo(assignee);
        issueDao.update(issue);
        return issue;
    }

    /** @throws IllegalStateException if the issue has no assignee yet. */
    public Issue startProgress(long id) throws EntityNotFoundException {
        Issue issue = getIssue(id);
        if (issue.getAssignedTo() == null || issue.getAssignedTo().isBlank()) {
            throw new IllegalStateException("cannot start progress on an unassigned issue");
        }
        issue.setStatus(IssueStatus.IN_PROGRESS);
        issueDao.update(issue);
        return issue;
    }

    public Issue resolveIssue(long id) throws EntityNotFoundException {
        return changeStatus(id, IssueStatus.RESOLVED);
    }

    public Issue closeIssue(long id) throws EntityNotFoundException {
        return changeStatus(id, IssueStatus.CLOSED);
    }

    public Issue reopenIssue(long id) throws EntityNotFoundException {
        return changeStatus(id, IssueStatus.OPEN);
    }

    private Issue changeStatus(long id, IssueStatus status) throws EntityNotFoundException {
        Issue issue = getIssue(id);
        issue.setStatus(status);
        issueDao.update(issue);
        return issue;
    }

    public Comment addComment(long issueId, String author, String body) throws EntityNotFoundException {
        getIssue(issueId); // confirms the issue exists before writing an orphaned comment
        return commentDao.create(new Comment(issueId, author, body));
    }

    public List<Issue> getAllIssues() {
        return issueDao.findAll();
    }

    public List<Issue> getIssuesByStatus(IssueStatus status) {
        return issueDao.findByStatus(status);
    }

    public List<Comment> getComments(long issueId) {
        return commentDao.findByIssue(issueId);
    }
}
