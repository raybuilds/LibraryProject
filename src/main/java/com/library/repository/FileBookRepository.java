package com.library.repository;

import com.library.model.Book;
import java.io.BufferedReader;
import java.io.File;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

public class FileBookRepository implements BookRepository {
    private static final String HEADER_PREFIX = "#LIBRARY_BOOKS_V";
    private static final int CURRENT_VERSION = 1;
    private final String fileName;

    public FileBookRepository(String fileName) {
        this.fileName = fileName;
    }

    @Override
    public Map<Integer, Book> loadAll() {
        Map<Integer, Book> books = new HashMap<>();
        try {
            File file = new File(fileName);
            if (!file.exists()) return books;

            try (BufferedReader br = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                String firstLine = br.readLine();
                if (firstLine == null) return books;

                int formatVersion = readVersion(firstLine);
                if (formatVersion == -1) {
                    // Legacy file with no header: treat first line as record.
                    processRecordLine(firstLine, books);
                } else if (formatVersion != CURRENT_VERSION) {
                    throw new IllegalStateException("Unsupported books file version: " + formatVersion);
                }

                String line;
                while ((line = br.readLine()) != null) {
                    try {
                        processRecordLine(line, books);
                    } catch (Exception ex) {
                        System.err.println("Skipping malformed record: " + line);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading file: " + e.getMessage());
        }

        return books;
    }

    @Override
    public void saveAll(Collection<Book> books) {
        Path target = Path.of(fileName);
        Path temp = Path.of(fileName + ".tmp");

        ArrayList<Book> orderedBooks = new ArrayList<>(books);
        orderedBooks.sort(Comparator.comparingInt(Book::getId));

        try (BufferedWriter bw = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
            bw.write(HEADER_PREFIX + CURRENT_VERSION);
            bw.newLine();
            for (Book book : orderedBooks) {
                bw.write(book.toFileString());
                bw.newLine();
            }
            bw.flush();
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception e) {
            try {
                Files.deleteIfExists(temp);
            } catch (Exception ignored) {
            }
            throw new IllegalStateException("Error saving books file: " + e.getMessage(), e);
        }
    }

    private int readVersion(String firstLine) {
        if (firstLine == null) return -1;
        String trimmed = firstLine.trim();
        if (!trimmed.startsWith(HEADER_PREFIX)) return -1;
        String value = trimmed.substring(HEADER_PREFIX.length()).trim();
        if (value.isEmpty()) throw new IllegalArgumentException("Missing file version");
        return Integer.parseInt(value);
    }

    private void processRecordLine(String line, Map<Integer, Book> books) {
        if (line == null) return;
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return;
        if (trimmed.startsWith("#")) return;

        ParsedBook parsed = parseLine(trimmed);
        books.put(parsed.id, new Book(parsed.id, parsed.title, parsed.author, parsed.issued, parsed.date));
    }

    private ParsedBook parseLine(String line) {
        if (line.contains("\t")) {
            String[] parts = line.split("\t", -1);
            if (parts.length < 5) throw new IllegalArgumentException("Invalid tab-delimited record");
            ParsedBook parsed = new ParsedBook(
                    Integer.parseInt(parts[0]),
                    Book.unescapeField(parts[1]),
                    Book.unescapeField(parts[2]),
                    Boolean.parseBoolean(parts[3]),
                    parts[4].equals("null") ? null : LocalDate.parse(parts[4]));
            validateParsedBook(parsed);
            return parsed;
        }

        String[] parts = line.split(",", 5);
        if (parts.length < 5) throw new IllegalArgumentException("Invalid legacy comma-delimited record");
        ParsedBook parsed = new ParsedBook(
                Integer.parseInt(parts[0]),
                parts[1],
                parts[2],
                Boolean.parseBoolean(parts[3]),
                parts[4].equals("null") ? null : LocalDate.parse(parts[4]));
        validateParsedBook(parsed);
        return parsed;
    }

    private void validateParsedBook(ParsedBook parsed) {
        if (parsed.id <= 0) throw new IllegalArgumentException("Book id must be positive");
        if (parsed.title == null || parsed.title.trim().isEmpty()) throw new IllegalArgumentException("Title missing");
        if (parsed.author == null || parsed.author.trim().isEmpty()) throw new IllegalArgumentException("Author missing");
        if (!parsed.issued && parsed.date != null) throw new IllegalArgumentException("Invalid issue date state");
        if (parsed.issued && parsed.date == null) throw new IllegalArgumentException("Issued book must have issue date");
    }

    private static class ParsedBook {
        private final int id;
        private final String title;
        private final String author;
        private final boolean issued;
        private final LocalDate date;

        private ParsedBook(int id, String title, String author, boolean issued, LocalDate date) {
            this.id = id;
            this.title = title;
            this.author = author;
            this.issued = issued;
            this.date = date;
        }
    }
}
