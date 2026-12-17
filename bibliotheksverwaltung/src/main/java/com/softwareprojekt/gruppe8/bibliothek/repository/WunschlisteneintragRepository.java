package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Wunschlisteneintrag;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

public interface WunschlisteneintragRepository extends JpaRepository<Wunschlisteneintrag, Long> {

    @EntityGraph(attributePaths = {"buch", "buch.autoren"})

    // neueste Wünsche zuerst
    List<Wunschlisteneintrag> findByBenutzerOrderByHinzugefuegtAmDesc(User benutzer);

    boolean existsByBenutzerAndBuch(User benutzer, Buch buch);

    // wird aufgerufen wenn das Buch in die Bibliothek übernommen wird
    void deleteByBenutzerAndBuch(User benutzer, Buch buch);

    @Query("select w.buch.id from Wunschlisteneintrag w where w.benutzer = :benutzer")
    Set<Long> findBuchIdsByBenutzer(@Param("benutzer") User benutzer);

    @Modifying
    @Transactional
    @Query("""
            delete from Wunschlisteneintrag w
            where w.benutzer.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}


