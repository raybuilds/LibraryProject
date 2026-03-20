package com.library.repository;

import com.library.model.Book;
import java.util.Collection;
import java.util.Map;

public interface BookRepository {
    Map<Integer, Book> loadAll();
    void saveAll(Collection<Book> books);
}
