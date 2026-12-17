package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface RegalRepository extends JpaRepository<Regal, Long> {

    // Regal-Übersicht: Einträge und Bücher mitladen.
    @EntityGraph(attributePaths = {"eintraege", "eintraege.buch"})
    List<Regal> findByBenutzerOrderByNameAsc(User benutzer);

    // Regal-Detailansicht: zusätzlich die Autoren.
    @EntityGraph(attributePaths = {
            "eintraege",
            "eintraege.buch",
            "eintraege.buch.autoren"
    })
    Optional<Regal> findWithEintraegeById(Long id);

    // Prüft, ob der Benutzer bereits ein Regal mit diesem Namen hat.
    boolean existsByBenutzerAndNameIgnoreCase(User benutzer, String name);

    @Modifying
    @Transactional
    @Query(value = """
            delete from regal_eintrag
            where regal_id in (
                select regal_id
                from regal
                where benutzer_id = :userId
            )
            """, nativeQuery = true)
    int loescheRegalVerknuepfungenVonNutzer(
            @Param("userId") Long userId
    );

    @Modifying
    @Transactional
    @Query("""
            delete from Regal r
            where r.benutzer.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}