package net.library.repository;

import net.library.model.entity.BookItem;
import net.library.repository.enums.BookItemStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookItemRepository {

    BookItem save(BookItem bookItem);

    Optional<BookItem> findById(UUID id);

    Optional<BookItem> findByIdAndUserId_Id(UUID bookItemId, UUID userId);

    List<BookItem> findAll();

    Page<BookItem> findAllByFilter(UUID bookItemId, UUID bookId, BookItemStatus status, LocalDateTime startDate,
                                   LocalDateTime endDate, Pageable pageable);

    List<BookItem> findAvailableBooksByBookId(UUID bookId);

    int borrowAction(UUID bookItemId, UUID userId, BookItemStatus status, LocalDateTime currentTime, LocalDate dueDate,
                     BookItemStatus currentStatus);

    int returnAction(UUID bookItemId, UUID userId, LocalDateTime currentTime);

    List<UUID> selectAvailableBookItemIdAndUpdate(UUID bookId, UUID userId, LocalDateTime currentTime, LocalDate dueDate);

    void deleteById(UUID id);

    void deleteAll();
}
