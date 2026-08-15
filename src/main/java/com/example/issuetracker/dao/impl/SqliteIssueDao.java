package com.example.issuetracker.dao.impl;

import com.example.issuetracker.dao.IssueDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.exception.DataAccessException;
import com.example.issuetracker.model.Issue;
import com.example.issuetracker.model.IssuePriority;
import com.example.issuetracker.model.IssueStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteIssueDao implements IssueDao {

    private final Database database;

    public SqliteIssueDao(Database database) {
        this.database = database;
    }

    @Override
    public Issue create(Issue issue) {
        String sql = "INSERT INTO issues (title, description, status, priority, reported_by, assigned_to, "
                + "created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindIssue(statement, issue);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                issue.setId(keys.getLong(1));
            }
            return issue;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create issue", e);
        }
    }

    @Override
    public Optional<Issue> findById(Long id) {
        String sql = "SELECT * FROM issues WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find issue id=" + id, e);
        }
    }

    @Override
    public List<Issue> findAll() {
        String sql = "SELECT * FROM issues ORDER BY id DESC";
        List<Issue> results = new ArrayList<>();
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list issues", e);
        }
    }

    @Override
    public List<Issue> findByStatus(IssueStatus status) {
        String sql = "SELECT * FROM issues WHERE status = ? ORDER BY id DESC";
        List<Issue> results = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list issues with status=" + status, e);
        }
    }

    @Override
    public void update(Issue issue) {
        String sql = "UPDATE issues SET title = ?, description = ?, status = ?, priority = ?, reported_by = ?, "
                + "assigned_to = ?, created_at = ?, updated_at = ? WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindIssue(statement, issue);
            statement.setLong(9, issue.getId());
            int rowsUpdated = statement.executeUpdate();
            if (rowsUpdated == 0) {
                throw new DataAccessException("No issue found with id=" + issue.getId() + " to update", null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update issue id=" + issue.getId(), e);
        }
    }

    private static void bindIssue(PreparedStatement statement, Issue issue) throws SQLException {
        statement.setString(1, issue.getTitle());
        statement.setString(2, issue.getDescription());
        statement.setString(3, issue.getStatus().name());
        statement.setString(4, issue.getPriority().name());
        statement.setString(5, issue.getReportedBy());
        statement.setString(6, issue.getAssignedTo());
        statement.setString(7, issue.getCreatedAt().toString());
        statement.setString(8, issue.getUpdatedAt().toString());
    }

    private static Issue mapRow(ResultSet rs) throws SQLException {
        return new Issue(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("description"),
                IssueStatus.valueOf(rs.getString("status")),
                IssuePriority.valueOf(rs.getString("priority")),
                rs.getString("reported_by"),
                rs.getString("assigned_to"),
                LocalDateTime.parse(rs.getString("created_at")),
                LocalDateTime.parse(rs.getString("updated_at")));
    }
}
