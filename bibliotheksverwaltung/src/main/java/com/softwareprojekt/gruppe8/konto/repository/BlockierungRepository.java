package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Blockierung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockierungRepository
        extends JpaRepository<Blockierung, Long> {

    boolean existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(
            User blockierender1,
            User blockierter1,
            User blockierender2,
            User blockierter2
    );

    boolean existsByBlockierenderAndBlockierter(
            User blockierender,
            User blockierter
    );

    void deleteByBlockierenderAndBlockierter(
            User blockierender,
            User blockierter
    );
}