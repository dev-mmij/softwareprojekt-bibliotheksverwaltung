//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

// Repository für die Verwaltung von Lesechallenges.
// Ermöglicht den Zugriff auf die PostgreSQL-Datenbank.

@Repository
public interface LesechallengeRepository
        extends JpaRepository<Lesechallenge, Long> {

    // Sperrt eine Challenge während einer Änderung oder eines Beitritts.
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select c from Lesechallenge c where c.id = :id")
    java.util.Optional<Lesechallenge> findGesperrtById(
            @org.springframework.data.repository.query.Param("id") Long id);
}