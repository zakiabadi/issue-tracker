package com.example.issuetracker.dao;

import com.example.issuetracker.dao.impl.SqliteCommentDao;
import com.example.issuetracker.dao.impl.SqliteIssueDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.model.Comment;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SqliteCommentDaoTest {

    private CommentDao commentDao;
    private long issueId;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        Database database = new Database(tempDir.resolve("tracker-test.db").toString());
        database.initializeSchema();
        commentDao = new SqliteCommentDao(database);
        issueId = new SqliteIssueDao(database).create(new Issue("T", "d", IssuePriority.LOW, "ana")).getId();
    }

    @Test
    void createPersistsAComment() {
        Comment saved = commentDao.create(new Comment(issueId, "zaki", "Looking into it"));

        Comment found = commentDao.findById(saved.getId()).orElseThrow();
        assertEquals("zaki", found.getAuthor());
        assertEquals("Looking into it", found.getBody());
    }

    @Test
    void findByIssueReturnsOnlyThatIssuesComments() {
        commentDao.create(new Comment(issueId, "zaki", "First"));
        commentDao.create(new Comment(issueId, "ana", "Second"));
        long otherIssueId = issueId + 999; // no such issue, just proving isolation by id

        List<Comment> comments = commentDao.findByIssue(issueId);
        List<Comment> otherComments = commentDao.findByIssue(otherIssueId);

        assertEquals(2, comments.size());
        assertEquals(0, otherComments.size());
    }
}
