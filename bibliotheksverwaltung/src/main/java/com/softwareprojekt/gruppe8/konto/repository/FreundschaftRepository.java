package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface FreundschaftRepository
        extends JpaRepository<Freundschaft, Long> {

    @EntityGraph(attributePaths = {
            "nutzer1", "nutzer1.profil",
            "nutzer2", "nutzer2.profil"
    })
    List<Freundschaft> findByNutzer1OrNutzer2(User nutzer1, User nutzer2);

    boolean existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
            User nutzer1a,
            User nutzer2a,
            User nutzer1b,
            User nutzer2b
    );

    @Modifying
    @Query("""
            delete from Freundschaft f
            where f.nutzer1.id = :userId
               or f.nutzer2.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);

    @Modifying
    @Query("""
            delete from Freundschaft f
            where (f.nutzer1.id = :userId1 and f.nutzer2.id = :userId2)
               or (f.nutzer1.id = :userId2 and f.nutzer2.id = :userId1)
            """)
    int loescheFreundschaft(
            @Param("userId1") Long userId1,
            @Param("userId2") Long userId2
    );
}
