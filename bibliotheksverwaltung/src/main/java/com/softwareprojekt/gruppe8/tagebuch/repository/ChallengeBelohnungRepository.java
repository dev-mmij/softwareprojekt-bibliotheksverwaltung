//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.time.LocalDate;

// Datenbankzugriff für erhaltene Challenge-Belohnungen
public interface ChallengeBelohnungRepository
        extends JpaRepository<ChallengeBelohnung, Long> {

    // Prüft, ob für eine Challenge bereits eine Belohnung vorhanden ist.
    boolean existsByLesechallenge_Id(Long challengeId);

    // Lädt nur die IDs der bereits belohnten Challenges des Benutzers.
    @Query("select b.lesechallenge.id from ChallengeBelohnung b where b.benutzerId = :id")
    List<Long> findeBelohnteChallengeIds(@Param("id") Long benutzerId);

    // Alle Belohnungen eines Benutzers anzeigen
    List<ChallengeBelohnung> findByBenutzerId(Long benutzerId);

    // Lädt die Challenge-Titel zusammen mit den Belohnungen ohne Einzelabfragen.
    @Query("select b from ChallengeBelohnung b join fetch b.lesechallenge where b.benutzerId = :id")
    List<ChallengeBelohnung> findeMitChallenge(@Param("id") Long benutzerId);

    // Lädt die tatsächlich vergebenen Belohnungen für die sichtbaren Challenges.
    @Query("select b from ChallengeBelohnung b join fetch b.lesechallenge c where b.benutzerId = :id and c.id in :challengeIds")
    List<ChallengeBelohnung> findeMitChallengeIds(@Param("id") Long benutzerId, @Param("challengeIds") List<Long> challengeIds);

    // Lädt nur Belohnungen im gewählten Zeitraum.
    @EntityGraph(attributePaths = "lesechallenge")
    List<ChallengeBelohnung> findByBenutzerIdAndVergebenAmBetween(Long benutzerId, LocalDate start, LocalDate ende);

    // Prüfen, ob ein Benutzer die Belohnung
// für eine Challenge bereits erhalten hat
    boolean existsByBenutzerIdAndLesechallenge_Id(
            Long benutzerId,
            Long challengeId
    );

    // Belohnungen einer bestimmten Challenge anzeigen
    List<ChallengeBelohnung> findByLesechallenge_Id(
            Long challengeId
    );
}
