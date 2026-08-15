package com.example.issuetracker.db;

import com.example.issuetracker.exception.DataAccessException;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Opens JDBC connections and applies the bundled schema.
 *
 * <p>Deliberately does not pool or hold a single shared connection: SQLite is file-based and
 * each DAO call opens a short-lived connection, does its work, and closes it
 * (try-with-resources). Fine at this application's scale.
 */
public final class Database {

    private final String jdbcUrl;

    public Database(String databaseFilePath) {
        this.jdbcUrl = "jdbc:sqlite:" + databaseFilePath;
    }

    public Connection getConnection() {
        try {
            Connection connection = DriverManager.getConnection(jdbcUrl);
            try (Statement statement = connection.createStatement()) {
                statement.execute("PRAGMA foreign_keys = ON");
            }
            return connection;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to open database connection: " + jdbcUrl, e);
        }
    }

    /** Creates all tables from {@code schema.sql} if they do not already exist. */
    public void initializeSchema() {
        String schemaSql = readSchemaResource();
        try (Connection connection = getConnection();
             Statement statement = connection.createStatement()) {
            for (String ddlStatement : splitStatements(schemaSql)) {
                statement.execute(ddlStatement);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to initialize schema", e);
        }
    }

    private String readSchemaResource() {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("schema.sql not found on classpath");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read schema.sql", e);
        }
    }

    /** Strips {@code --} comment lines out before splitting on {@code ;} - see the inventory
     *  project's README for why doing this the other way around silently drops statements. */
    private static Iterable<String> splitStatements(String schemaSql) {
        String withoutComments = Arrays.stream(schemaSql.split("\n"))
                .filter(line -> !line.strip().startsWith("--"))
                .collect(Collectors.joining("\n"));

        return Arrays.stream(withoutComments.split(";"))
                .map(String::strip)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toList());
    }
}
