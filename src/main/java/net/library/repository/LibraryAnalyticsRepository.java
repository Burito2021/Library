package net.library.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Read-only analytics queries.
 */
public interface LibraryAnalyticsRepository {

    /**
     * Ranks books by borrow count. All filters are optional: a {@code null} filter is ignored.
     * Books with the same count are ordered by id, so the order is stable across page requests.
     */
    Page<MostBorrowedBook> findMostBorrowedBooks(
            LocalDateTime actionFrom,
            LocalDateTime actionTo,
            LocalDateTime createdFrom,
            LocalDateTime createdTo,
            Integer publicationYearFrom,
            Integer publicationYearTo,
            Pageable pageable
    );

    /**
     * All counters in one statement, so they are read from the same database snapshot and cannot disagree
     * with each other when books or borrows are written concurrently.
     */
    Counters getCounters();

    record MostBorrowedBook(UUID bookId, String title, String author, Integer publicationYear, long borrowCount) {
    }

    record Counters(long totalBooks, long totalAuthors, long totalBorrows) {
    }
}
