package com.softwareprojekt.gruppe8.katalog.repository;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/**
 * AutorRepository ist ein Repository-Interface, das CRUD-Operationen für die Autor-Entität bereitstellt.
 * 
 * @author Marco Mijatovic
 */

public interface AutorRepository extends JpaRepository<Autor, Long> {
    
    Optional<Autor> findByNameIgnoreCase(String name);
    
    // z.B. nützlich für Suchfelder in Vaadin (findet z. B. "King" in "Stephen King")
    List<Autor> findByNameContainingIgnoreCase(String nameFragment);
}
