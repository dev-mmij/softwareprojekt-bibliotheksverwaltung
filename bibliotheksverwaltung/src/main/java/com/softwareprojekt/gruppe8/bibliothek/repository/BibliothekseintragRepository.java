package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

// Spring baut die SQL-Abfragen automatisch aus den Methodennamen
public interface BibliothekseintragRepository extends JpaRepository<Bibliothekseintrag, Long> {

    // alle Bücher eines Benutzers - Buch und Autoren werden mitgeladen
    @EntityGraph(attributePaths = {"buch", "buch.autoren"})
    List<Bibliothekseintrag> findByBenutzer(User benutzer);

    // Readlist: Status MOECHTE_ICH_LESEN, sortiert nach Position
    @EntityGraph(attributePaths = {"buch", "buch.autoren"})
    List<Bibliothekseintrag> findByBenutzerAndLesestatusOrderByReadlistPositionAsc(User benutzer, Lesestatus lesestatus);

    Optional<Bibliothekseintrag> findByBenutzerAndBuch(User benutzer, Buch buch);

    boolean existsByBenutzerAndBuch(User benutzer, Buch buch);

    // brauche ich um die nächste freie Position auf der Readlist zu berechnen
    long countByBenutzerAndLesestatus(User benutzer, Lesestatus lesestatus);

    // nur die Buch-IDs laden statt der ganzen Bücher, ist schneller
    @Query("select e.buch.id from Bibliothekseintrag e where e.benutzer = :benutzer")
    Set<Long> findBuchIdsByBenutzer(@Param("benutzer") User benutzer);
}