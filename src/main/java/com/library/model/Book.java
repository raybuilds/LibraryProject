package com.library.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class Book {
    private final int id;
    private final String title;
    private final String author;
    private boolean isIssued;
    private LocalDate issueDate;

    public Book(int id, String title, String author) {
        this(id, title, author, false, null);
    }

    public Book(int id, String title, String author, boolean isIssued, LocalDate issueDate) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.isIssued = isIssued;
        this.issueDate = issueDate;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getAuthor() { return author; }
    public boolean isIssued() { return isIssued; }
    public LocalDate getIssueDate() { return issueDate; }

    public void issue() {
        isIssued = true;
        issueDate = LocalDate.now();
    }

    public void returnBook() {
        isIssued = false;
        issueDate = null;
    }

    public void restoreIssueState(boolean issued, LocalDate date) {
        isIssued = issued;
        issueDate = date;
    }

    public String getStatus() {
        if (!isIssued) return "Available";
        if (issueDate == null) return "Issued (date unknown)";
        long days = ChronoUnit.DAYS.between(issueDate, LocalDate.now());
        return "Issued (" + days + " days)";
    }

    public String toFileString() {
        return id + "\t" + escapeField(title) + "\t" + escapeField(author) + "\t" +
                isIssued + "\t" +
                (issueDate == null ? "null" : issueDate.toString());
    }

    private static String escapeField(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("\t", "\\t")
                .replace("\n", "\\n")
                .replace("\r", "\\r");
    }

    public static String unescapeField(String value) {
        StringBuilder sb = new StringBuilder();
        boolean escaping = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (escaping) {
                if (c == 't') sb.append('\t');
                else if (c == 'n') sb.append('\n');
                else if (c == 'r') sb.append('\r');
                else sb.append(c);
                escaping = false;
            } else if (c == '\\') {
                escaping = true;
            } else {
                sb.append(c);
            }
        }
        if (escaping) sb.append('\\');
        return sb.toString();
    }
}
