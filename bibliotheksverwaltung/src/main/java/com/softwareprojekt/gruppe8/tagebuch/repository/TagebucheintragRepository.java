//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    // Lädt mögliche Buchabschlüsse einschließlich der gesamten positiven Lesehistorie.
    // Der Zeitraum begrenzt nur die Kandidaten, nicht die Summierung der Buchseiten.
    @Query("select b.id as buchId, b.titel as titel, b.isbn as isbn, "
            + "e.beendetAm as bibliotheksdatum, b.seitenzahl as buchseiten, "
            + "coalesce(sum(t.geleseneSeiten), 0L) as dokumentierteSeiten, max(t.datum) as letzterLesetag "
            + "from Bibliothekseintrag e join e.buch b "
            + "left join Tagebucheintrag t on t.benutzerId = e.benutzer.id "
            + "and t.buch.id = b.id and t.geleseneSeiten > 0 and t.datum <= :heute "
            + "where e.benutzer.id = :id and e.lesestatus = :status "
            + "and (e.beendetAm between :start and :ende or exists "
            + "(select x.id from Tagebucheintrag x where x.benutzerId = :id "
            + "and x.buch.id = b.id and x.geleseneSeiten > 0 and x.datum between :start and :ende)) "
            + "group by e.beendetAm, b.titel, b.isbn, b.id, b.seitenzahl")
    List<Buchabschluss.Projektion> findeGeleseneBuecherImZeitraum(@Param("id") Long benutzerId,
                                                                  @Param("status") Lesestatus status,
                                                                  @Param("start") LocalDate start,
                                                                  @Param("ende") LocalDate ende,
                                                                  @Param("heute") LocalDate heute);

    // Ermittelt die dokumentierten Seiten und den letzten positiven Lesetag eines eigenen Buches.
    @Query("select coalesce(sum(t.geleseneSeiten), 0), max(t.datum) from Tagebucheintrag t "
            + "where t.benutzerId = :id and t.buch.id = :buchId "
            + "and t.geleseneSeiten > 0 and t.datum <= :heute")
    List<Object[]> findeAbschlussdaten(@Param("id") Long benutzerId, @Param("buchId") Long buchId,
                                       @Param("heute") LocalDate heute);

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
    // Gruppiert die dokumentierten Seiten nach Lesetag und Buch für den Kalender.
    @Query("select t.datum, b.id, b.titel, b.isbn, sum(t.geleseneSeiten) "
            + "from Tagebucheintrag t join t.buch b where t.benutzerId = :id "
            + "and t.datum between :start and :ende and t.geleseneSeiten > 0 "
            + "group by t.datum, b.id, b.titel, b.isbn order by t.datum, b.titel, b.id")
    List<Object[]> findeKalenderBuchseiten(@Param("id") Long benutzerId,
                                           @Param("start") LocalDate start,
                                           @Param("ende") LocalDate ende);

    // Lädt eine Seite des persönlichen Bücherarchivs ohne vollständige Entitäten.
    @Query(value = "select b.id, b.titel, b.isbn, b.seitenzahl, e.beendetAm "
            + "from Bibliothekseintrag e join e.buch b "
            + "where e.benutzer.id = :id and e.lesestatus = :status "
            + "order by case when e.beendetAm is null then 1 else 0 end, e.beendetAm desc, e.id desc",
            countQuery = "select count(e) from Bibliothekseintrag e "
                    + "where e.benutzer.id = :id and e.lesestatus = :status")
    Page<Object[]> findeArchivseite(@Param("id") Long benutzerId,
                                    @Param("status") Lesestatus status, Pageable pageable);

    // Sucht nach Titel oder Autor und sortiert die Ergebnisse bereits in der Datenbank.
    @Query(value = "select b.id, b.titel, b.isbn, b.seitenzahl, e.beendetAm, e.begonnenAm "
            + "from Bibliothekseintrag e join e.buch b "
            + "where e.benutzer.id = :id and e.lesestatus = :status "
            + "and (:suche = '' or locate(lower(:suche), lower(b.titel)) > 0 "
            + "or exists (select a.id from Buch suchbuch join suchbuch.autoren a "
            + "where suchbuch.id = b.id and locate(lower(:suche), lower(a.name)) > 0)) "
            + "order by case when :sortierung = 'titel' then lower(b.titel) else null end asc, "
            + "case when e.beendetAm is null then 1 else 0 end, "
            + "case when :sortierung = 'alt' then e.beendetAm else null end asc, "
            + "case when :sortierung <> 'alt' then e.beendetAm else null end desc, e.id desc",
            countQuery = "select count(e) from Bibliothekseintrag e join e.buch b "
                    + "where e.benutzer.id = :id and e.lesestatus = :status "
                    + "and (:suche = '' or locate(lower(:suche), lower(b.titel)) > 0 "
                    + "or exists (select a.id from Buch suchbuch join suchbuch.autoren a "
                    + "where suchbuch.id = b.id and locate(lower(:suche), lower(a.name)) > 0))")
    Page<Object[]> findeGefilterteArchivseite(@Param("id") Long benutzerId,
                                              @Param("status") Lesestatus status,
                                              @Param("suche") String suche,
                                              @Param("sortierung") String sortierung, Pageable pageable);

    // Lädt die Anzahl der eigenen Einträge und Notizen für die aktuelle Archivseite.
    @Query("select t.buch.id, count(t), sum(case when t.notiz is not null and trim(t.notiz) <> '' then 1 else 0 end) "
            + "from Tagebucheintrag t where t.benutzerId = :id and t.buch.id in :buchIds group by t.buch.id")
    List<Object[]> findeArchivEintragszahlen(@Param("id") Long benutzerId, @Param("buchIds") List<Long> buchIds);

    // Lädt die Autorennamen der eigenen Archivbücher in einer gemeinsamen Abfrage.
    @Query("select b.id, a.name from Bibliothekseintrag e join e.buch b join b.autoren a "
            + "where e.benutzer.id = :id and b.id in :buchIds order by a.name")
    List<Object[]> findeArchivAutoren(@Param("id") Long benutzerId, @Param("buchIds") List<Long> buchIds);
}
