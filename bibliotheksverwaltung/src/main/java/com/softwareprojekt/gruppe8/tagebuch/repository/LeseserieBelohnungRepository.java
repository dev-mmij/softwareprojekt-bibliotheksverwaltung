//@author Daniil Ovetckii
package com.softwareprojekt.gruppe8.tagebuch.repository;
import com.softwareprojekt.gruppe8.tagebuch.domain.LeseserieBelohnung;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;

public interface LeseserieBelohnungRepository extends JpaRepository<LeseserieBelohnung, Long> {
    // Lädt alle erreichten Meilensteine.
    List<LeseserieBelohnung> findByBenutzerId(Long benutzerId);

    // Lädt nur Belohnungen im gewählten Zeitraum.
    List<LeseserieBelohnung> findByBenutzerIdAndVergebenAmBetween(Long benutzerId, LocalDate start, LocalDate ende);
    // Lädt nur die bereits erhaltenen Stufennummern.
    @Query("select b.tage from LeseserieBelohnung b where b.benutzerId = :id")
    List<Integer> findeErhalteneStufen(@Param("id") Long benutzerId);

    // Verhindert doppelte Vergaben auch bei parallelen Anfragen in PostgreSQL.
    @Modifying
    @Query(value = "INSERT INTO leseserie_belohnung (benutzer_id, tage, punkte, abzeichen_name, vergeben_am) VALUES (:id, :tage, :punkte, :name, :datum) ON CONFLICT (benutzer_id, tage) DO NOTHING", nativeQuery = true)
    int vergebe(@Param("id") Long id, @Param("tage") int tage, @Param("punkte") int punkte, @Param("name") String name, @Param("datum") LocalDate datum);
}
