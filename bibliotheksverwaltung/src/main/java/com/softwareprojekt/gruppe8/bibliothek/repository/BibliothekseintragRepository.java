package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.Set;

// Zugriff auf die Tabelle bibliothekseintrag
// Spring baut die SQL-Abfragen automatisch aus den Methodennamen
// Grundmethoden wie save, findById und delete kommen von JpaRepository
public interface BibliothekseintragRepository
        extends JpaRepository<Bibliothekseintrag, Long> {

    // Alle Bücher eines Benutzers, inklusive Buch und Autoren.
    // @EntityGraph = Buch und Autoren in derselben Abfrage gleich mitladen
    @EntityGraph(attributePaths = {"buch", "buch.autoren"})
    List<Bibliothekseintrag> findByBenutzer(User benutzer);

    // Readlist = alle Einträge mit "Möchte ich lesen", sortiert nach Platz (1, 2, 3 ...)
    @EntityGraph(attributePaths = {"buch", "buch.autoren"})
    List<Bibliothekseintrag>
    findByBenutzerAndLesestatusOrderByReadlistPositionAsc(
            User benutzer,
            Lesestatus lesestatus
    );

    // für buchEntfernen(user, buch), wenn man nur das Buch kennt und nicht den Eintrag (For-You-Seite)
    Optional<Bibliothekseintrag> findByBenutzerAndBuch(
            User benutzer,
            Buch buch
    );

    boolean existsByBenutzerAndBuch(User benutzer, Buch buch);

    long countByBenutzerAndLesestatus(
            User benutzer,
            Lesestatus lesestatus
    );

    @Query("""
            select e.buch.id
            from Bibliothekseintrag e
            where e.benutzer = :benutzer
            """)
    Set<Long> findBuchIdsByBenutzer(
            @Param("benutzer") User benutzer
    );

    /**
     * Entfernt Regal-Verknüpfungen zu Bibliothekseinträgen dieses Nutzers.
     * Die Buchdatensätze selbst werden dadurch nicht gelöscht.
     */
    @Modifying
    @Transactional
    @Query(value = """
            delete from regal_eintrag
            where eintrag_id in (
                select eintrag_id
                from bibliothekseintrag
                where benutzer_id = :userId
            )
            """, nativeQuery = true)
    int loescheRegalVerknuepfungenZuBibliothekseintraegen(
            @Param("userId") Long userId
    );

    @Modifying
    @Transactional
    @Query("""
            delete from Bibliothekseintrag e
            where e.benutzer.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}