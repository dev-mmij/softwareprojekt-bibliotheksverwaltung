//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.EntityGraph;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

// Repository für die Teilnahme an Lesechallenges.
// Verwaltet die Verbindung zwischen Benutzern und Challenges.

@Repository
public interface ChallengeTeilnahmeRepository
        extends JpaRepository<ChallengeTeilnahme, Long> {

    // Findet alle Teilnahmen eines bestimmten Benutzers.
    @EntityGraph(attributePaths = "lesechallenge")
    List<ChallengeTeilnahme> findByBenutzerId(Long benutzerId);

    // Findet alle Teilnahmen an einer bestimmten Challenge.
    List<ChallengeTeilnahme> findByLesechallenge_Id(Long challengeId);

    // Prüft, ob mindestens eine Teilnahme für die Challenge vorhanden ist.
    boolean existsByLesechallenge_Id(Long challengeId);

    // Serialisiert Schreiboperationen für einen Benutzer, auch ohne vorhandene Teilnahme.
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended('readly:challenge:' || cast(:benutzerId as text), 0))", nativeQuery = true)
    Integer sperreBenutzer(@Param("benutzerId") Long benutzerId);

    // Findet die Teilnahme eines Benutzers an einer Challenge.
    Optional<ChallengeTeilnahme> findByBenutzerIdAndLesechallenge_Id(
            Long benutzerId,
            Long challengeId
    );

    // Prüft, ob ein Benutzer bereits an einer Challenge teilnimmt.
    boolean existsByBenutzerIdAndLesechallenge_Id(
            Long benutzerId,
            Long challengeId
    );
    // Sperrt die Teilnahme während einer Statusänderung.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ChallengeTeilnahme t where t.benutzerId = :benutzerId and t.lesechallenge.id = :challengeId")
    Optional<ChallengeTeilnahme> findGesperrt(@Param("benutzerId") Long benutzerId, @Param("challengeId") Long challengeId);

    // Sperrt nur Teilnahmen mit dem angegebenen Status in fester Reihenfolge.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ChallengeTeilnahme t where t.benutzerId = :benutzerId and t.status = :status order by t.id")
    List<ChallengeTeilnahme> findGesperrtByBenutzerIdAndStatus(@Param("benutzerId") Long benutzerId,
            @Param("status") TeilnahmeStatus status);

    // Sperrt die Teilnahmen eines Benutzers in fester Reihenfolge.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ChallengeTeilnahme t where t.benutzerId = :benutzerId order by t.id")
    List<ChallengeTeilnahme> findGesperrtByBenutzerId(@Param("benutzerId") Long benutzerId);
}
