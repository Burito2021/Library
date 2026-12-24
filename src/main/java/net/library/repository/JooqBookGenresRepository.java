package net.library.repository;

import com.example.jooq.generated.Tables;
import lombok.RequiredArgsConstructor;
import net.library.model.entity.BookGenre;
import net.library.model.entity.Genre;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record;
import org.jooq.Table;
import org.springframework.stereotype.Repository;

import java.util.UUID;

import static org.jooq.impl.DSL.*;

@Repository
@RequiredArgsConstructor
public class JooqBookGenresRepository implements BookGenresRepository {
    private final DSLContext dsl;

    @Override
    public BookGenre save(BookGenre bookGenre) {
        if (bookGenre.getId() == null) {
            bookGenre.setId(UUID.randomUUID());
        }
        var genreId = bookGenre.getGenre() != null ? bookGenre.getGenre().getId() : null;

        dsl.insertInto(Tables.BOOK_GENRES)
                .set(Tables.BOOK_GENRES.ID, bookGenre.getId())
                .set( Tables.BOOK_GENRES.BOOK_ID, bookGenre.getBook_id())
                .set(Tables.BOOK_GENRES.GENRE_ID, genreId)
                .onConflict(Tables.BOOK_GENRES.ID)
                .doUpdate()
                .set(Tables.BOOK_GENRES.BOOK_ID, bookGenre.getBook_id())
                .set(Tables.BOOK_GENRES.GENRE_ID, genreId)
                .execute();

        return bookGenre;
    }

    @Override
    public void deleteAll() {
        dsl.delete(Tables.BOOK_GENRES).execute();
    }

    private BookGenre map(Record r) {
        Genre genre = null;
        if (r.get( Tables.GENRES.ID) != null) {
            genre = new Genre();
            genre.setId(r.get(Tables.GENRES.ID ));
            genre.setName(r.get(Tables.GENRES.NAME));
        }
        return new BookGenre()
                .setId(r.get(Tables.BOOK_GENRES.ID))
                .setBook_id(r.get(Tables.BOOK_GENRES.BOOK_ID))
                .setGenre(genre);
    }
}
