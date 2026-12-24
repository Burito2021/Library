package net.library.repository;

import net.library.model.entity.BookItemHistory;

import java.util.List;

public interface BookItemHistoryRepository {

    BookItemHistory save(BookItemHistory history);

    List<BookItemHistory> findAll();

    void deleteAll();
}
