package net.library.repository;

import net.library.model.entity.Genre;

import java.util.UUID;

public interface GenreRepository  {

    Genre save(Genre genre);

    void deleteAll();
}
