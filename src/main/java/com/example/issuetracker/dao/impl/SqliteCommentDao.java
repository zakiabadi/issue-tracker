package com.example.issuetracker.dao.impl;

import com.example.issuetracker.dao.CommentDao;
import com.example.issuetracker.db.Database;
import com.example.issuetracker.exception.DataAccessException;
import com.example.issuetracker.model.Comment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqliteCommentDao implements CommentDao {

    private final Database database;

    public SqliteCommentDao(Database database) {
        this.database = database;
    }

    @Override
    public Comment create(Comment comment) {
        String sql = "INSERT INTO comments (issue_id, author, body, created_at) VALUES (?, ?, ?, ?)";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, comment.getIssueId());
            statement.setString(2, comment.getAuthor());
            statement.setString(3, comment.getBody());
            statement.setString(4, comment.getCreatedAt().toString());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                keys.next();
                comment.setId(keys.getLong(1));
            }
            return comment;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to create comment", e);
        }
    }

    @Override
    public Optional<Comment> findById(Long id) {
        String sql = "SELECT * FROM comments WHERE id = ?";
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to find comment id=" + id, e);
        }
    }

    @Override
    public List<Comment> findAll() {
        String sql = "SELECT * FROM comments ORDER BY id";
        List<Comment> results = new ArrayList<>();
        try (Connection connection = database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(sql)) {
            while (rs.next()) {
                results.add(mapRow(rs));
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list comments", e);
        }
    }

    @Override
    public List<Comment> findByIssue(long issueId) {
        String sql = "SELECT * FROM comments WHERE issue_id = ? ORDER BY id";
        List<Comment> results = new ArrayList<>();
        try (Connection connection = database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, issueId);
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list comments for issue id=" + issueId, e);
        }
    }

    @Override
    public void update(Comment comment) {
        throw new UnsupportedOperationException("comments are immutable once posted");
    }

    private static Comment mapRow(ResultSet rs) throws SQLException {
        return new Comment(
                rs.getLong("id"),
                rs.getLong("issue_id"),
                rs.getString("author"),
                rs.getString("body"),
                LocalDateTime.parse(rs.getString("created_at")));
    }
}
