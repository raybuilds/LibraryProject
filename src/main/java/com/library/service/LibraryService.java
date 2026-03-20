package com.library.service;

import com.library.model.Book;
import com.library.repository.BackupBookRepository;
import com.library.repository.BookRepository;
import com.library.repository.FileBookRepository;
import com.library.repository.SqliteBookRepository;
import com.library.security.AuthService;
import com.library.security.Session;
import com.library.util.AuditLogger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;

public class LibraryService {
    private static final String PROP_REPO_TYPE = "library.repo.type";
    private static final String DEFAULT_REPO_TYPE = "sqlite";
    private static final String PROP_BOOKS_FILE = "library.books.file";
    private static final String PROP_BOOKS_BACKUPS = "library.books.backups";
    private static final String PROP_SQLITE_FILE = "library.sqlite.file";

    private final BookRepository repository;
    private final Map<Integer, Book> books;
    private int bookIdCounter = 1;

    public LibraryService() {
        this(defaultRepository());
    }

    public LibraryService(BookRepository repository) {
        this.repository = repository;
        this.books = repository.loadAll();
        for (Integer id : books.keySet()) {
            bookIdCounter = Math.max(bookIdCounter, id + 1);
        }
    }

    public void addBook(Session session, String title, String author) {
        requireAdmin(session);
        String cleanTitle = title == null ? "" : title.trim();
        String cleanAuthor = author == null ? "" : author.trim();
        if (cleanTitle.isEmpty() || cleanAuthor.isEmpty()) {
            throw new IllegalArgumentException("Title and author are required.");
        }

        Book created = new Book(bookIdCounter, cleanTitle, cleanAuthor);
        int createdId = bookIdCounter;
        books.put(createdId, created);
        try {
            repository.saveAll(books.values());
            AuditLogger.log("BOOK_ADD", "user=" + session.getUsername() + ", id=" + createdId
                    + ", title=" + cleanTitle + ", author=" + cleanAuthor);
            bookIdCounter++;
        } catch (RuntimeException ex) {
            books.remove(createdId);
            throw ex;
        }
    }

    public boolean removeBook(Session session, int id) {
        requireAdmin(session);
        Book book = books.get(id);
        if (book != null && !book.isIssued()) {
            books.remove(id);
            try {
                repository.saveAll(books.values());
                AuditLogger.log("BOOK_REMOVE", "user=" + session.getUsername() + ", id=" + id);
                return true;
            } catch (RuntimeException ex) {
                books.put(id, book);
                throw ex;
            }
        }
        AuditLogger.log("BOOK_REMOVE_FAIL", "user=" + session.getUsername() + ", id=" + id);
        return false;
    }

    public boolean issueBook(Session session, int id) {
        requireAuthenticated(session);
        Book book = books.get(id);
        if (book != null && !book.isIssued()) {
            boolean previousIssued = book.isIssued();
            LocalDate previousIssueDate = book.getIssueDate();
            book.issue();
            try {
                repository.saveAll(books.values());
                AuditLogger.log("BOOK_ISSUE", "user=" + session.getUsername() + ", id=" + id);
                return true;
            } catch (RuntimeException ex) {
                book.restoreIssueState(previousIssued, previousIssueDate);
                throw ex;
            }
        }
        AuditLogger.log("BOOK_ISSUE_FAIL", "user=" + session.getUsername() + ", id=" + id);
        return false;
    }

    public boolean returnBook(Session session, int id) {
        requireAuthenticated(session);
        Book book = books.get(id);
        if (book != null && book.isIssued()) {
            boolean previousIssued = book.isIssued();
            LocalDate previousIssueDate = book.getIssueDate();
            book.returnBook();
            try {
                repository.saveAll(books.values());
                AuditLogger.log("BOOK_RETURN", "user=" + session.getUsername() + ", id=" + id);
                return true;
            } catch (RuntimeException ex) {
                book.restoreIssueState(previousIssued, previousIssueDate);
                throw ex;
            }
        }
        AuditLogger.log("BOOK_RETURN_FAIL", "user=" + session.getUsername() + ", id=" + id);
        return false;
    }

    public Collection<Book> getAllBooks() {
        ArrayList<Book> snapshot = new ArrayList<>(books.values());
        snapshot.sort(Comparator.comparingInt(Book::getId));
        return Collections.unmodifiableList(snapshot);
    }

    private void requireAuthenticated(Session session) {
        if (session == null || session.getUsername() == null || session.getUsername().trim().isEmpty()) {
            throw new SecurityException("Authentication required.");
        }
    }

    private void requireAdmin(Session session) {
        requireAuthenticated(session);
        if (session.getRole() != AuthService.Role.ADMIN) {
            throw new SecurityException("Admin role required.");
        }
    }

    private static BookRepository defaultRepository() {
        String repoType = System.getProperty(PROP_REPO_TYPE, DEFAULT_REPO_TYPE).trim().toLowerCase();
        if ("sqlite".equals(repoType)) {
            String sqliteFile = System.getProperty(PROP_SQLITE_FILE, "library.db").trim();
            if (sqliteFile.isEmpty()) sqliteFile = "library.db";
            return new SqliteBookRepository(sqliteFile);
        }

        String booksFile = System.getProperty(PROP_BOOKS_FILE, "books.txt").trim();
        if (booksFile.isEmpty()) booksFile = "books.txt";

        int backups = 10;
        String backupRaw = System.getProperty(PROP_BOOKS_BACKUPS, "10").trim();
        try {
            backups = Math.max(1, Integer.parseInt(backupRaw));
        } catch (NumberFormatException ignored) {
        }

        return new BackupBookRepository(booksFile, backups, new FileBookRepository(booksFile));
    }
}
