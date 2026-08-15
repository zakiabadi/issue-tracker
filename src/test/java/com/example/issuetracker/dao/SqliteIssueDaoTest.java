package com.example.issuetracker.dao;

import com.example.issuetracker.dao.impl.SqliteIssueDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.model.IssueStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SqliteIssueDaoTest {

    private IssueDao issueDao;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        Database database = new Database(tempDir.resolve("tracker-test.db").toString());
        database.initializeSchema();
        issueDao = new SqliteIssueDao(database);
    }

    @Test
    void createAssignsGeneratedIdAndDefaultsToOpen() {
        Issue saved = issueDao.create(new Issue("Title", "desc", IssuePriority.LOW, "ana"));

        assertTrue(saved.getId() > 0);
        assertEquals(IssueStatus.OPEN, saved.getStatus());
        assertNull(saved.getAssignedTo());
    }

    @Test
    void findByIdReturnsWhatWasSaved() {
        Issue saved = issueDao.create(new Issue("Crash on save", "desc", IssuePriority.CRITICAL, "ana"));

        Issue found = issueDao.findById(saved.getId()).orElseThrow();

        assertEquals("Crash on save", found.getTitle());
        assertEquals(IssuePriority.CRITICAL, found.getPriority());
    }

    @Test
    void updatePersistsStatusAndAssigneeChanges() {
        Issue saved = issueDao.create(new Issue("Title", "desc", IssuePriority.MEDIUM, "ana"));

        saved.setAssignedTo("zaki");
        saved.setStatus(IssueStatus.IN_PROGRESS);
        issueDao.update(saved);

        Issue found = issueDao.findById(saved.getId()).orElseThrow();
        assertEquals("zaki", found.getAssignedTo());
        assertEquals(IssueStatus.IN_PROGRESS, found.getStatus());
    }

    @Test
    void findByStatusFiltersCorrectly() {
        issueDao.create(new Issue("Open one", "d", IssuePriority.LOW, "ana"));
        Issue closed = issueDao.create(new Issue("Closed one", "d", IssuePriority.LOW, "ana"));
        closed.setStatus(IssueStatus.CLOSED);
        issueDao.update(closed);

        List<Issue> open = issueDao.findByStatus(IssueStatus.OPEN);

        assertEquals(1, open.size());
        assertEquals("Open one", open.get(0).getTitle());
    }
}
