//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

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
