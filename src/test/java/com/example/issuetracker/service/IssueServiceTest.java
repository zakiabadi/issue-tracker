package com.example.issuetracker.service;

import com.example.issuetracker.exception.EntityNotFoundException;
import com.example.issuetracker.model.Comment;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.model.IssueStatus;
import com.example.issuetracker.testutil.FakeCommentDao;
import com.example.issuetracker.testutil.FakeIssueDao;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class IssueServiceTest {

    private FakeIssueDao issueDao;
    private FakeCommentDao commentDao;
    private IssueService issueService;

    @BeforeEach
    void setUp() {
        issueDao = new FakeIssueDao();
        commentDao = new FakeCommentDao();
        issueService = new IssueService(issueDao, commentDao);
    }

    @Test
    void createIssueDefaultsToOpenWithNoAssignee() {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.MEDIUM, "ana");

        assertEquals(IssueStatus.OPEN, issue.getStatus());
        assertNull(issue.getAssignedTo());
    }

    @Test
    void assignIssueSetsTheAssignee() throws EntityNotFoundException {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.MEDIUM, "ana");

        Issue assigned = issueService.assignIssue(issue.getId(), "zaki");

        assertEquals("zaki", assigned.getAssignedTo());
    }

    @Test
    void startProgressRequiresAnAssignee() {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.MEDIUM, "ana");

        assertThrows(IllegalStateException.class, () -> issueService.startProgress(issue.getId()));
    }

    @Test
    void startProgressSucceedsOnceAssigned() throws EntityNotFoundException {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.MEDIUM, "ana");
        issueService.assignIssue(issue.getId(), "zaki");

        Issue started = issueService.startProgress(issue.getId());

        assertEquals(IssueStatus.IN_PROGRESS, started.getStatus());
    }

    @Test
    void resolveAndCloseMoveThroughTheLifecycle() throws EntityNotFoundException {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.LOW, "ana");
        issueService.assignIssue(issue.getId(), "zaki");
        issueService.startProgress(issue.getId());

        issueService.resolveIssue(issue.getId());
        Issue closed = issueService.closeIssue(issue.getId());

        assertEquals(IssueStatus.CLOSED, closed.getStatus());
    }

    @Test
    void reopenSetsStatusBackToOpen() throws EntityNotFoundException {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.LOW, "ana");
        issueService.assignIssue(issue.getId(), "zaki");
        issueService.startProgress(issue.getId());
        issueService.resolveIssue(issue.getId());
        issueService.closeIssue(issue.getId());

        Issue reopened = issueService.reopenIssue(issue.getId());

        assertEquals(IssueStatus.OPEN, reopened.getStatus());
    }

    @Test
    void addCommentPersistsAndLinksToTheIssue() throws EntityNotFoundException {
        Issue issue = issueService.createIssue("Title", "desc", IssuePriority.LOW, "ana");

        Comment comment = issueService.addComment(issue.getId(), "zaki", "Looking into it");

        assertEquals(issue.getId(), comment.getIssueId());
        assertEquals(1, issueService.getComments(issue.getId()).size());
    }

    @Test
    void addCommentToMissingIssueThrows() {
        assertThrows(EntityNotFoundException.class, () -> issueService.addComment(999L, "zaki", "text"));
    }

    @Test
    void assigningAMissingIssueThrows() {
        assertThrows(EntityNotFoundException.class, () -> issueService.assignIssue(999L, "zaki"));
    }

    @Test
    void issuesCanBeFilteredByStatus() {
        Issue open = issueService.createIssue("Open one", "d", IssuePriority.LOW, "ana");
        issueService.createIssue("Also open", "d", IssuePriority.LOW, "ana");

        assertEquals(2, issueService.getIssuesByStatus(IssueStatus.OPEN).size());
        assertEquals(0, issueService.getIssuesByStatus(IssueStatus.CLOSED).size());
    }
}
