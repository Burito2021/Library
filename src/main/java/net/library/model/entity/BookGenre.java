package net.library.model.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.util.UUID;

@Data
@Accessors(chain = true)
public class BookGenre {
    private UUID id;

    private UUID book_id;

    private Genre genre;
}
