//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Repository für die Verwaltung der Lesetagebucheinträge.
@Repository
public interface TagebucheintragRepository
        extends JpaRepository<Tagebucheintrag, Long> {

    // Serialisiert Änderungen am Tagebuch eines Benutzers bis zum Transaktionsende.
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended('readly:tagebuch:' || cast(:benutzerId as text), 0))", nativeQuery = true)
    Integer sperreBenutzer(@Param("benutzerId") Long benutzerId);

    // Lädt nur den eigenen Bibliothekseintrag mit Buch und Autoren für das Tagebuch.
    @Query("select distinct e from Bibliothekseintrag e join fetch e.buch b left join fetch b.autoren where e.benutzer.id = :id and b.id = :buchId")
    Optional<Bibliothekseintrag> findeEigenenBibliothekseintrag(@Param("id") Long benutzerId, @Param("buchId") Long buchId);

    // Lädt ausschließlich die Bücher mit dem ausgewählten Lesestatus.
    @Query("select distinct e from Bibliothekseintrag e join fetch e.buch b left join fetch b.autoren where e.benutzer.id = :id and e.lesestatus = :status")
    List<Bibliothekseintrag> findeBibliothekseintraege(@Param("id") Long benutzerId, @Param("status") Lesestatus status);

    // Lädt nur Abschlussdatum, Titel und ISBN der gelesenen Bücher im Kalenderzeitraum.
    @Query("select e.beendetAm, b.titel, b.isbn from Bibliothekseintrag e join e.buch b "
            + "where e.benutzer.id = :id and e.lesestatus = :status "
            + "and e.beendetAm between :start and :ende order by e.beendetAm, b.titel, b.id")
    List<Object[]> findeGeleseneBuecherImZeitraum(@Param("id") Long benutzerId,
                                                  @Param("status") Lesestatus status,
                                                  @Param("start") LocalDate start,
                                                  @Param("ende") LocalDate ende);

    // Summiert alle bisher im Tagebuch erfassten positiven Leseseiten eines Benutzers.
    @Query("select coalesce(sum(t.geleseneSeiten), 0) from Tagebucheintrag t where t.benutzerId = :id and t.datum <= :heute and t.geleseneSeiten > 0")
    long summiereGeleseneSeiten(@Param("id") Long benutzerId, @Param("heute") LocalDate heute);

    // Summiert die Seiten eines Buches direkt in der Datenbank.
    @Query("select coalesce(sum(t.geleseneSeiten), 0) from Tagebucheintrag t where t.benutzerId = :id and t.buch.id = :buchId")
    long summiereBuchseiten(@Param("id") Long benutzerId, @Param("buchId") Long buchId);

    // Summiert die Seiten eines Buches an einem bestimmten Tag.
    @Query("select coalesce(sum(t.geleseneSeiten), 0) from Tagebucheintrag t where t.benutzerId = :id and t.buch.id = :buchId and t.datum = :datum")
    long summiereBuchseitenAmTag(@Param("id") Long benutzerId, @Param("buchId") Long buchId, @Param("datum") LocalDate datum);

    // Summiert alle Seiten des Benutzers an einem bestimmten Tag.
    @Query("select coalesce(sum(t.geleseneSeiten), 0) from Tagebucheintrag t where t.benutzerId = :id and t.datum = :datum")
    long summiereTagesseiten(@Param("id") Long benutzerId, @Param("datum") LocalDate datum);

    // Ermittelt die Seitenzahlen der ausgewählten Bücher mit einer Gruppenabfrage.
    @Query("select t.buch.id, sum(t.geleseneSeiten) from Tagebucheintrag t where t.benutzerId = :id and t.buch.id in :buchIds group by t.buch.id")
    List<Object[]> findeBuchsummen(@Param("id") Long benutzerId, @Param("buchIds") List<Long> buchIds);

    // Ermittelt die positiven Seitenzahlen je Lesetag innerhalb des Zeitraums.
    @Query("select t.datum, sum(t.geleseneSeiten) from Tagebucheintrag t where t.benutzerId = :id and t.datum between :start and :ende and t.geleseneSeiten > 0 group by t.datum")
    List<Object[]> findeTagessummen(@Param("id") Long benutzerId, @Param("start") LocalDate start, @Param("ende") LocalDate ende);

    // Findet alle Tagebucheinträge eines Benutzers.
    // Sortiert nach Datum: neueste Einträge zuerst.
    List<Tagebucheintrag> findByBenutzerIdOrderByDatumDesc(
            Long benutzerId
    );

    // Findet die Einträge eines Benutzers zu einem bestimmten Buch.
    List<Tagebucheintrag> findByBenutzerIdAndBuch_IdOrderByDatumDesc(Long benutzerId, Long buchId);

    // Findet die Einträge eines Benutzers zu einem Buch an einem bestimmten Tag.
    List<Tagebucheintrag> findByBenutzerIdAndBuch_IdAndDatum(Long benutzerId, Long buchId, LocalDate datum);

    // Lädt nur die unterschiedlichen aktiven Lesetage eines Benutzers.
    @Query("select distinct t.datum from Tagebucheintrag t where t.benutzerId = :id and t.datum <= :heute and t.geleseneSeiten > 0")
    List<LocalDate> findeLesetage(@Param("id") Long id, @Param("heute") LocalDate heute);

    // Findet alle Tagebucheinträge zu einem bestimmten Buch.
    List<Tagebucheintrag> findByBuch_Id(Long buchId);

    // Findet alle Einträge eines Benutzers in einem Zeitraum.
    List<Tagebucheintrag> findByBenutzerIdAndDatumBetween(
            Long benutzerId,
            LocalDate startdatum,
            LocalDate enddatum
    );
}