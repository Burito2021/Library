package net.library.repository;

import com.example.jooq.generated.Tables;
import lombok.RequiredArgsConstructor;
import net.library.model.entity.Genre;
import org.jooq.DSLContext;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JooqGenreRepository implements GenreRepository {
    private final DSLContext dsl;

    @Override
    public Genre save(Genre genre) {
        if (genre.getId() == null) {
            genre.setId(UUID.randomUUID());
        }

        dsl.insertInto(Tables.GENRES)
                .set(Tables.GENRES.ID, genre.getId())
                .set(Tables.GENRES.NAME, genre.getName())
                .onConflict(Tables.GENRES.ID)
                .doUpdate()
                .set(Tables.GENRES.ID, genre.getId())
                .set(Tables.GENRES.NAME, genre.getName())
                .execute();

        return genre;
    }

    @Override
    public void deleteAll() {
        dsl.delete(Tables.GENRES)
                .execute();
    }
}
