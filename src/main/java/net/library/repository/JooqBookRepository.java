package net.library.repository;

import lombok.RequiredArgsConstructor;
import net.library.model.entity.Book;
import net.library.model.entity.BookGenre;
import net.library.model.entity.BookItem;
import net.library.model.entity.Genre;
import net.library.repository.enums.BookItemStatus;
import org.jooq.DSLContext;
import org.jooq.Record;
import org.jooq.SortField;
import org.jooq.Table;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.example.jooq.generated.Tables.BOOKS;
import static com.example.jooq.generated.Tables.BOOK_GENRES;
import static com.example.jooq.generated.Tables.BOOK_ITEMS;
import static com.example.jooq.generated.Tables.GENRES;
import static com.example.jooq.generated.Tables.USERS;

@Repository
@RequiredArgsConstructor
public class JooqBookRepository implements BookRepository {
    private final DSLContext dsl;

    @Override
    public Book save(Book book) {
        if (book.getId() == null) {
            book.setId(UUID.randomUUID());
        }

        var saved = dsl.insertInto(BOOKS)
                .set(BOOKS.ID, book.getId())
                .set(BOOKS.TITLE, book.getTitle())
                .set(BOOKS.AUTHOR, book.getAuthor())
                .set(BOOKS.DESCRIPTION, book.getDescription())
                .set(BOOKS.PUBLISHER, book.getPublisher())
                .set(BOOKS.EDITION, book.getEdition())
                .set(BOOKS.PUBLICATION_YEAR, book.getPublicationYear())
                .set(BOOKS.DELETED_AT, book.getDeletedAt())
                .onConflict(BOOKS.ID)
                .doUpdate()
                .set(BOOKS.TITLE, book.getTitle())
                .set(BOOKS.AUTHOR, book.getAuthor())
                .set(BOOKS.DESCRIPTION, book.getDescription())
                .set(BOOKS.PUBLISHER, book.getPublisher())
                .set(BOOKS.EDITION, book.getEdition())
                .set(BOOKS.PUBLICATION_YEAR, book.getPublicationYear())
                .set(BOOKS.UPDATED_AT, book.getUpdatedAt())
                .set(BOOKS.CREATED_AT, book.getCreatedAt())
                .set(BOOKS.DELETED_AT, book.getDeletedAt())
                .returning(BOOKS.CREATED_AT, BOOKS.UPDATED_AT)
                .fetchOne();

        return book.setCreatedAt(saved.getCreatedAt())
                .setUpdatedAt(saved.getUpdatedAt());
    }

    @Override
    public Optional<Book> findById(UUID id) {
        var books = dsl.selectFrom(BOOKS)
                .where(BOOKS.ID.eq(id))
                .fetch(this::toBook);

        return withRelations(books).stream().findFirst();
    }

    @Override
    public List<Book> findAll() {
        return withRelations(dsl.selectFrom(BOOKS).fetch(this::toBook));
    }

    @Override
    public Page<Book> findAll(Pageable pageable) {
        var books = dsl.selectFrom(BOOKS)
                .orderBy(orderBy(BOOKS, pageable.getSort()))
                .limit(pageable.getPageSize())
                .offset(pageable.getOffset())
                .fetch(this::toBook);

        return new PageImpl<>(withRelations(books), pageable, dsl.fetchCount(BOOKS));
    }

    @Override
    public void deleteById(UUID id) {
        dsl.deleteFrom(BOOKS)
                .where(BOOKS.ID.eq(id))
                .execute();
    }

    @Override
    public void deleteAll() {
        dsl.deleteFrom(BOOKS).execute();
    }

    // Loads book items (with their users) and genres for all books in two queries, as the JPA eager joins did.
    private List<Book> withRelations(List<Book> books) {
        if (books.isEmpty()) {
            return books;
        }
        var ids = books.stream().map(Book::getId).toList();

        var items = dsl.select()
                .from(BOOK_ITEMS)
                .leftJoin(USERS).on(USERS.ID.eq(BOOK_ITEMS.USER_ID))
                .where(BOOK_ITEMS.BOOK_ID.in(ids))
                .fetchGroups(BOOK_ITEMS.BOOK_ID, JooqBookRepository::toBookItem);

        var genres = dsl.select()
                .from(BOOK_GENRES)
                .join(GENRES).on(GENRES.ID.eq(BOOK_GENRES.GENRE_ID))
                .where(BOOK_GENRES.BOOK_ID.in(ids))
                .fetchGroups(BOOK_GENRES.BOOK_ID, this::toBookGenre);

        books.forEach(book -> book
                .setBookItemList(items.getOrDefault(book.getId(), new ArrayList<>()))
                .setBookGenres(genres.getOrDefault(book.getId(), new ArrayList<>())));
        return books;
    }

    // Sort properties are entity field names (e.g. createdAt), the columns are snake_case (created_at).
    static List<SortField<?>> orderBy(Table<?> table, Sort sort) {
        return sort.stream().<SortField<?>>map(order -> {
            var field = table.field(order.getProperty().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase());
            if (field == null) {
                throw new IllegalArgumentException("Unknown sort property: " + order.getProperty());
            }
            return order.isAscending() ? field.asc() : field.desc();
        }).toList();
    }

    private Book toBook(Record r) {
        return new Book()
                .setId(r.get(BOOKS.ID))
                .setTitle(r.get(BOOKS.TITLE))
                .setAuthor(r.get(BOOKS.AUTHOR))
                .setDescription(r.get(BOOKS.DESCRIPTION))
                .setPublisher(r.get(BOOKS.PUBLISHER))
                .setEdition(r.get(BOOKS.EDITION))
                .setPublicationYear(r.get(BOOKS.PUBLICATION_YEAR))
                .setUpdatedAt(r.get(BOOKS.UPDATED_AT))
                .setCreatedAt(r.get(BOOKS.CREATED_AT))
                .setDeletedAt(r.get(BOOKS.DELETED_AT));
    }

    static BookItem toBookItem(Record r) {
        var user = r.get(USERS.ID) != null ? JooqUserRepository.toUser(r) : null;
        return new BookItem()
                .setId(r.get(BOOK_ITEMS.ID))
                .setBookId(r.get(BOOK_ITEMS.BOOK_ID))
                .setStatus(BookItemStatus.valueOf(r.get(BOOK_ITEMS.STATUS).getLiteral()))
                .setUserId(user)
                .setBorrowedAt(r.get(BOOK_ITEMS.BORROWED_AT))
                .setReturnedAt(r.get(BOOK_ITEMS.RETURNED_AT))
                .setUpdatedAt(r.get(BOOK_ITEMS.UPDATED_AT))
                .setCreatedAt(r.get(BOOK_ITEMS.CREATED_AT))
                .setDeletedAt(r.get(BOOK_ITEMS.DELETED_AT))
                .setDueDate(r.get(BOOK_ITEMS.DUE_DATE))
                .setVersion(r.get(BOOK_ITEMS.VERSION));
    }

    private BookGenre toBookGenre(Record r) {
        return new BookGenre()
                .setId(r.get(BOOK_GENRES.ID))
                .setBook_id(r.get(BOOK_GENRES.BOOK_ID))
                .setGenre(new Genre(r.get(GENRES.ID), r.get(GENRES.NAME)));
    }
}
