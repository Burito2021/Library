package net.library.model.entity;

import lombok.Data;
import lombok.experimental.Accessors;
import net.library.repository.enums.BookItemStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Accessors(chain = true)
public class BookItem {

    private UUID id;

    private UUID bookId;

    private BookItemStatus status;

    private User userId;

    private LocalDateTime borrowedAt;

    private LocalDateTime returnedAt;

    private LocalDateTime updatedAt;

    private LocalDateTime createdAt;

    private LocalDateTime deletedAt;

    private LocalDate dueDate;

    private Long version;
}
