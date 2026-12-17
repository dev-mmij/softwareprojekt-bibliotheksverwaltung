package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Datenzugriff fuer Nachrichten.
 */
public interface NachrichtRepository extends JpaRepository<Nachricht, Long> {

    /**
     * Ladet die vollstaendige Unterhaltung in einer Abfrage
     */
    @Query("""
            select n
            from Nachricht n
            join fetch n.absender a
            where (n.absender.id = :eigenerUserId and n.empfaenger.id = :freundId)
               or (n.absender.id = :freundId and n.empfaenger.id = :eigenerUserId)
            order by n.gesendetAm asc
            """)
    List<Nachricht> findeUnterhaltung(
            @Param("eigenerUserId") Long eigenerUserId,
            @Param("freundId") Long freundId
    );

    /**
     * Ungelesene Nachrichten eines Absenders beim eigenen Nutzer.
     */
    @Query("""
            select count(n)
            from Nachricht n
            where n.absender.id = :freundId
              and n.empfaenger.id = :eigenerUserId
              and n.gelesen = false
            """)
    long zaehleUngelesene(
            @Param("eigenerUserId") Long eigenerUserId,
            @Param("freundId") Long freundId
    );

    /**
     * Ungelesen-Zaehler fuer mehrere Absender in einer Abfrage.
     */
    @Query("""
            select n.absender.id, count(n)
            from Nachricht n
            where n.empfaenger.id = :eigenerUserId
              and n.absender.id in :freundIds
              and n.gelesen = false
            group by n.absender.id
            """)
    List<Object[]> zaehleUngeleseneGruppiert(
            @Param("eigenerUserId") Long eigenerUserId,
            @Param("freundIds") Collection<Long> freundIds
    );

    /**
     * Ein UPDATE statt Laden, Aendern und Speichern jeder Nachricht.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Nachricht n
            set n.gelesen = true
            where n.absender.id = :freundId
              and n.empfaenger.id = :eigenerUserId
              and n.gelesen = false
            """)
    int markiereGelesen(
            @Param("eigenerUserId") Long eigenerUserId,
            @Param("freundId") Long freundId
    );

    /**
     * Nachrichten eines Nutzers entfernen
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Nachricht n
            where n.absender.id = :userId
               or n.empfaenger.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
