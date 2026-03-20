package com.library.repository;

import com.library.model.Book;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class SqliteBookRepository implements BookRepository {
    private final String jdbcUrl;

    public SqliteBookRepository(String dbFilePath) {
        String safePath = dbFilePath == null || dbFilePath.trim().isEmpty() ? "library.db" : dbFilePath.trim();
        this.jdbcUrl = "jdbc:sqlite:" + safePath;
        ensureDriverLoaded();
        initializeSchema();
    }

    @Override
    public Map<Integer, Book> loadAll() {
        Map<Integer, Book> books = new HashMap<>();
        initializeSchema();

        String sql = "SELECT id, title, author, issued, issue_date FROM books";
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                try {
                    int id = rs.getInt("id");
                    String title = rs.getString("title");
                    String author = rs.getString("author");
                    boolean issued = rs.getInt("issued") == 1;
                    String issueDateRaw = rs.getString("issue_date");
                    LocalDate issueDate = issueDateRaw == null ? null : LocalDate.parse(issueDateRaw);
                    if (issued && issueDate == null) {
                        throw new IllegalArgumentException("Issued row has null issue_date");
                    }
                    books.put(id, new Book(id, title, author, issued, issueDate));
                } catch (Exception rowEx) {
                    System.err.println("Skipping malformed sqlite row: " + rowEx.getMessage());
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to load books from sqlite: " + ex.getMessage(), ex);
        }

        return books;
    }

    @Override
    public void saveAll(Collection<Book> books) {
        initializeSchema();

        String deleteSql = "DELETE FROM books";
        String insertSql = "INSERT INTO books(id, title, author, issued, issue_date) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(jdbcUrl)) {
            conn.setAutoCommit(false);
            try (PreparedStatement deleteStmt = conn.prepareStatement(deleteSql);
                 PreparedStatement insertStmt = conn.prepareStatement(insertSql)) {
                deleteStmt.executeUpdate();

                for (Book book : books) {
                    insertStmt.setInt(1, book.getId());
                    insertStmt.setString(2, book.getTitle());
                    insertStmt.setString(3, book.getAuthor());
                    insertStmt.setInt(4, book.isIssued() ? 1 : 0);
                    if (book.getIssueDate() == null) {
                        insertStmt.setString(5, null);
                    } else {
                        insertStmt.setString(5, book.getIssueDate().toString());
                    }
                    insertStmt.addBatch();
                }

                insertStmt.executeBatch();
                conn.commit();
            } catch (Exception ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to save books to sqlite: " + ex.getMessage(), ex);
        }
    }

    private void initializeSchema() {
        String sql = "CREATE TABLE IF NOT EXISTS books (" +
                "id INTEGER PRIMARY KEY, " +
                "title TEXT NOT NULL, " +
                "author TEXT NOT NULL, " +
                "issued INTEGER NOT NULL, " +
                "issue_date TEXT NULL)";
        try (Connection conn = DriverManager.getConnection(jdbcUrl);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize sqlite schema: " + ex.getMessage(), ex);
        }
    }

    private void ensureDriverLoaded() {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new IllegalStateException("SQLite JDBC driver is not available in runtime classpath.", ex);
        }
    }
}
