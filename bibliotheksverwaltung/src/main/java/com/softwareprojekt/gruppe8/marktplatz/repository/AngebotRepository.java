package com.softwareprojekt.gruppe8.marktplatz.repository;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AngebotRepository extends JpaRepository<Angebot, Long> {

    @EntityGraph(attributePaths = {"buch", "verkaeufer", "verkaeufer.profil"})
    List<Angebot> findByStatus(Angebot.Status status);

    @EntityGraph(attributePaths = {"buch", "verkaeufer", "verkaeufer.profil"})
    List<Angebot> findByVerkaeufer(User verkaeufer);

    @EntityGraph(attributePaths = {"buch", "verkaeufer", "verkaeufer.profil"})
    Optional<Angebot> findById(Long id);

    @Modifying
    @Query("delete from Angebot a where a.verkaeufer.id = :userId")
    int loescheAlleVonVerkaeufer(@Param("userId") Long userId);
}