//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallenge;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.Optional;

public interface FreundeChallengeRepository extends JpaRepository<FreundeChallenge, Long> {
    // Serialisiert die Erstellung pro Benutzer, damit das Limit auch parallel gilt.
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended('readly:freunde-challenge:' || cast(:id as text), 0))", nativeQuery = true)
    Integer sperreErsteller(@Param("id") Long id);

    long countByErstellerIdAndBeendetFalseAndEnddatumGreaterThanEqual(Long id, LocalDate heute);

    // Sperrt ausschließlich die betreffende Challenge während einer Statusänderung.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from FreundeChallenge c where c.id = :id and exists (select t.id from FreundeChallengeTeilnahme t where t.challenge = c and t.benutzerId = :benutzerId)")
    Optional<FreundeChallenge> findeGesperrt(@Param("id") Long id, @Param("benutzerId") Long benutzerId);
}
