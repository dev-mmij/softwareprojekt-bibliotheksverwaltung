package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;

import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RegalRepository extends JpaRepository<Regal, Long> {

    // Regal-Übersicht: Einträge und Bücher mitladen
    @EntityGraph(attributePaths = {"eintraege", "eintraege.buch"})
    List<Regal> findByBenutzerOrderByNameAsc(User benutzer);

    // Regal-Detailansicht: zusätzlich die Autoren
    @EntityGraph(attributePaths = {"eintraege", "eintraege.buch", "eintraege.buch.autoren"})
    Optional<Regal> findWithEintraegeById(Long id);

    // prüft ob es den Regalnamen schon gibt, Groß- und Kleinschreibung egal
    boolean existsByBenutzerAndNameIgnoreCase(User benutzer, String name);
}