package com.example.issuetracker;

import com.example.issuetracker.dao.impl.SqliteCommentDao;
import com.example.issuetracker.dao.impl.SqliteIssueDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.exception.EntityNotFoundException;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.service.IssueService;

/**
 * Small runnable demonstration of the system end to end against a real SQLite file. Not part
 * of the automated test suite.
 */
public final class App {

    private App() {
    }

    public static void main(String[] args) throws EntityNotFoundException {
        Database database = new Database("issue-tracker-demo.db");
        database.initializeSchema();

        IssueService issueService = new IssueService(new SqliteIssueDao(database), new SqliteCommentDao(database));

        Issue issue = issueService.createIssue(
                "Login page throws 500 on empty password", "Steps to reproduce: ...",
                IssuePriority.HIGH, "qa-ana");
        System.out.println("Reported: " + issue);

        issueService.assignIssue(issue.getId(), "dev-zaki");
        issueService.startProgress(issue.getId());
        issueService.addComment(issue.getId(), "dev-zaki", "Repro'd locally, fix incoming.");
        Issue resolved = issueService.resolveIssue(issue.getId());

        System.out.println("Resolved: " + resolved);
        System.out.println("Comments: " + issueService.getComments(issue.getId()).size());
    }
}
