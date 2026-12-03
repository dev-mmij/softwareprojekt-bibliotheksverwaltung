package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FreundschaftsanfrageRepository
        extends JpaRepository<Freundschaftsanfrage, Long> {

    List<Freundschaftsanfrage> findByEmpfaengerAndStatus(
            User empfaenger,
            Anfragestatus status
    );

    List<Freundschaftsanfrage> findByAbsenderAndStatus(
            User absender,
            Anfragestatus status
    );

    boolean existsByAbsenderAndEmpfaengerAndStatus(
            User absender,
            User empfaenger,
            Anfragestatus status
    );
}