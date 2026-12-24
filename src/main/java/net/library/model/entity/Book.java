package net.library.model.entity;

import lombok.Data;
import lombok.experimental.Accessors;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Data
@Accessors(chain = true)
public class Book {
    private UUID id;

    private String title;

    private String author;

    private String description;

    private String publisher;

    private String edition;

    private Integer publicationYear;

    private LocalDateTime updatedAt;

    private LocalDateTime createdAt;

    private LocalDateTime deletedAt;

    private List<BookItem> bookItemList;

    private List<BookGenre> bookGenres;
}
