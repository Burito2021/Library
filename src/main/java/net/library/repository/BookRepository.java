package net.library.repository;

import net.library.model.entity.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookRepository {

    Book save(Book book);

    Optional<Book> findById(UUID id);

    List<Book> findAll();

    Page<Book> findAll(Pageable pageable);

    void deleteById(UUID id);

    void deleteAll();
}
