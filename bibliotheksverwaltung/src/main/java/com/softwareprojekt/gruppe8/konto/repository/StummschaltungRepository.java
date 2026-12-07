package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StummschaltungRepository
        extends JpaRepository<Stummschaltung, Long> {

    boolean existsByNutzer_IdAndFreund_Id(Long nutzerId, Long freundId);

    Optional<Stummschaltung> findByNutzer_IdAndFreund_Id(
            Long nutzerId,
            Long freundId
    );
}