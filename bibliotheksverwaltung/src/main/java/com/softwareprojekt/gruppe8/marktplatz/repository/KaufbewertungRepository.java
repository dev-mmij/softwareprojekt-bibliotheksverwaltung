package com.softwareprojekt.gruppe8.marktplatz.repository;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kaufbewertung;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;


public interface KaufbewertungRepository extends JpaRepository<Kaufbewertung, Long> {
    List<Kaufbewertung> findByKauf(Kauf kauf);
    List<Kaufbewertung> findByKaufAngebotVerkaeufer(User verkaeufer);

    @Modifying
    @Query("""
            delete from Kaufbewertung kb
            where kb.kauf.kaeufer.id = :userId
               or kb.kauf.angebot.verkaeufer.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
