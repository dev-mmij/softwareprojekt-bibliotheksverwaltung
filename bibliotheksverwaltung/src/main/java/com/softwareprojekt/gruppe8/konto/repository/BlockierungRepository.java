package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Blockierung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Blockierung b
            where b.blockierender.id = :userId
               or b.blockierter.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}