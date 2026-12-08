//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.repository;

import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeTeilnahmeStatus;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FreundeChallengeTeilnahmeRepository extends JpaRepository<FreundeChallengeTeilnahme, Long> {
    Optional<FreundeChallengeTeilnahme> findByChallenge_IdAndBenutzerId(Long challengeId, Long benutzerId);
    List<FreundeChallengeTeilnahme> findByChallenge_IdAndStatus(Long challengeId, FreundeTeilnahmeStatus status);

    // Liefert nur eigene Einladungen und Teilnahmen; die Seitengröße wird in SQL begrenzt.
    @Query(value = "select t from FreundeChallengeTeilnahme t join fetch t.challenge c where t.benutzerId = :id "
            + "and ((:modus = 0 and t.status = :angenommen and c.beendet = false and c.enddatum >= :heute) "
            + "or (:modus = 1 and t.status = :eingeladen and c.beendet = false and c.enddatum >= :heute) "
            + "or (:modus = 2 and (c.beendet = true or c.enddatum < :heute or t.status not in (:angenommen, :eingeladen)))) order by c.id desc",
            countQuery = "select count(t) from FreundeChallengeTeilnahme t join t.challenge c where t.benutzerId = :id "
                    + "and ((:modus = 0 and t.status = :angenommen and c.beendet = false and c.enddatum >= :heute) "
                    + "or (:modus = 1 and t.status = :eingeladen and c.beendet = false and c.enddatum >= :heute) "
                    + "or (:modus = 2 and (c.beendet = true or c.enddatum < :heute or t.status not in (:angenommen, :eingeladen))))")
    Page<FreundeChallengeTeilnahme> findeSeite(@Param("id") Long id, @Param("modus") int modus,
                                               @Param("heute") LocalDate heute, @Param("angenommen") FreundeTeilnahmeStatus angenommen,
                                               @Param("eingeladen") FreundeTeilnahmeStatus eingeladen, Pageable pageable);

    // Gibt nur Summen zurück, keine persönlichen Tagebucheinträge oder Notizen.
    @Query("select t.benutzerId, t.datum, sum(t.geleseneSeiten) from Tagebucheintrag t "
            + "where t.benutzerId in :ids and t.datum between :start and :ende and t.geleseneSeiten > 0 "
            + "and (:buchId is null or t.buch.id = :buchId) group by t.benutzerId, t.datum")
    List<Object[]> findeSeitensummen(@Param("ids") List<Long> ids, @Param("start") LocalDate start,
                                     @Param("ende") LocalDate ende, @Param("buchId") Long buchId);

    // Berücksichtigt den tatsächlichen Abschluss bei vollständig dokumentierten Büchern.
    @Query("select e.benutzer.id, b.id, e.beendetAm, b.seitenzahl, coalesce(sum(t.geleseneSeiten),0), max(t.datum) "
            + "from Bibliothekseintrag e join e.buch b left join Tagebucheintrag t on t.benutzerId = e.benutzer.id "
            + "and t.buch.id = b.id and t.geleseneSeiten > 0 and t.datum <= :heute "
            + "where e.benutzer.id in :ids and e.lesestatus = :status and (:buchId is null or b.id = :buchId) "
            + "and (e.beendetAm between :start and :ende or exists (select x.id from Tagebucheintrag x "
            + "where x.benutzerId = e.benutzer.id and x.buch.id = b.id and x.geleseneSeiten > 0 and x.datum between :start and :ende)) "
            + "group by e.benutzer.id, b.id, e.beendetAm, b.seitenzahl")
    List<Object[]> findeBuchabschluesse(@Param("ids") List<Long> ids, @Param("start") LocalDate start,
                                        @Param("ende") LocalDate ende, @Param("heute") LocalDate heute,
                                        @Param("buchId") Long buchId, @Param("status") com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus status);

    // Begrenzte Katalogsuche ohne Laden von Beschreibungen oder Beziehungen.
    @Query("select b.id, b.titel, b.isbn from Buch b where locate(lower(:text), lower(b.titel)) > 0 "
            + "or locate(lower(:text), lower(coalesce(b.isbn,''))) > 0 order by b.titel, b.id")
    List<Object[]> sucheBuecher(@Param("text") String text, Pageable pageable);
}
