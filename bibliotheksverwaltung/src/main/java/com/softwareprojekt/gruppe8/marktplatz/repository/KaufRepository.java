package com.softwareprojekt.gruppe8.marktplatz.repository;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;



public interface KaufRepository extends JpaRepository<Kauf, Long> {
    @EntityGraph(attributePaths = {"kaeufer", "kaeufer.profil", "angebot", "angebot.buch", "angebot.verkaeufer", "angebot.verkaeufer.profil"})
    List<Kauf> findByKaeufer(User kaeufer);

    @EntityGraph(attributePaths = {"kaeufer", "kaeufer.profil", "angebot", "angebot.buch", "angebot.verkaeufer", "angebot.verkaeufer.profil"})
    List<Kauf> findByAngebotVerkaeufer(User verkaeufer);

    @Modifying
    @Query("""
            delete from Kauf k
            where k.kaeufer.id = :userId
               or k.angebot.verkaeufer.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
