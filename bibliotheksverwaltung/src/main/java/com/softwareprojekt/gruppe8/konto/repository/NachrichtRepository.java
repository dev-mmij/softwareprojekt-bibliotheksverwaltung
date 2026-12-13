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
 *
 * <p>Alle Abfragen arbeiten mit IDs statt mit geladenen Entitaeten: Die
 * ID-Varianten kommen ohne Join auf {@code user} aus und erzeugen keinen
 * zusaetzlichen Persistence-Context-Eintrag.</p>
 */
public interface NachrichtRepository extends JpaRepository<Nachricht, Long> {

    /**
     * Ladet die vollstaendige Unterhaltung in einer Abfrage. Der Absender
     * wird per Join Fetch mitgeladen, weil er fuer die Zuordnung
     * "eigene / fremde Nachricht" gebraucht wird.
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
     *
     * @return je Zeile [Absender-Id, Anzahl]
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
     * {@code clearAutomatically} raeumt den Persistence Context auf, damit
     * danach keine veralteten {@code Nachricht}-Instanzen im Speicher liegen.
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
     * Nachrichten eines Nutzers entfernen. Passt nur, wenn Nachricht genau
     * einen Empfaenger hat; bei einer Mehrfachbeziehung statt der
     * Empfaenger-ID eine Beziehungstabelle loeschen.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Nachricht n
            where n.absender.id = :userId
               or n.empfaenger.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
