package com.softwareprojekt.gruppe8.katalog.repository;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * BuchRepository ist ein Repository-Interface, das CRUD-Operationen für die Buch-Entität bereitstellt.
 * 
 * @author Marco Mijatovic
 */

public interface BuchRepository extends JpaRepository<Buch, Long> {
    @EntityGraph(attributePaths = {"autoren", "genres", "verlag"})
    Optional<Buch> findByIsbn(String isbn);

    List<Buch> findByTitelContainingIgnoreCase(String titelFragment);

    // Lädt Buch inklusive Verlag, Autoren und Genres direkt mit
    @EntityGraph(attributePaths = {"verlag", "autoren", "genres"})
    List<Buch> findAll();

    @EntityGraph(attributePaths = {"verlag", "autoren", "genres"})
    Optional<Buch> findWithDetailsById(Long id);
}
