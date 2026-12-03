package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FreundschaftRepository
        extends JpaRepository<Freundschaft, Long> {

    List<Freundschaft> findByNutzer1OrNutzer2(User nutzer1, User nutzer2);

    boolean existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
            User nutzer1a, User nutzer2a,
            User nutzer1b, User nutzer2b
    );
}