package com.softwareprojekt.gruppe8.katalog.repository;

import com.softwareprojekt.gruppe8.katalog.entity.Verlag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/**
 * VerlagRepository ist ein Repository-Interface, das CRUD-Operationen für die Verlag-Entität bereitstellt.
 * 
 * @author Marco Mijatovic
 */

public interface VerlagRepository extends JpaRepository<Verlag, Long> {
    
    Optional<Verlag> findByNameIgnoreCase(String name);
    
    boolean existsByNameIgnoreCase(String name);
}
