package net.library.repository;

import net.library.model.entity.BookGenre;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookGenresRepository {
    BookGenre save(BookGenre bookGenre);
//    List<BookGenre> saveAll(Collection<BookGenre> bookGenres);
//    Optional<BookGenre> findById(UUID id);
//    List<BookGenre> findAll();
//    void deleteById(UUID id);
    void deleteAll();
}
