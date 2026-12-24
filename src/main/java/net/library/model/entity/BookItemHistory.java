package net.library.model.entity;

import lombok.Data;
import lombok.experimental.Accessors;
import net.library.repository.enums.BookAction;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Accessors(chain = true)
public class BookItemHistory {
    private UUID id;

    private UUID itemId;

    private UUID userId;

    private LocalDateTime actionAt;

    private BookAction actionType;
}
