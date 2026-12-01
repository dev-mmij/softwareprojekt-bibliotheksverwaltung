package com.softwareprojekt.gruppe8.marktplatz.repository;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;



public interface KaufRepository extends JpaRepository<Kauf, Long> {
    List<Kauf> findByKaeufer(User kaeufer);
    List<Kauf> findByAngebotVerkaeufer(User verkaeufer);
}

