package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FreundschaftsanfrageRepository
        extends JpaRepository<Freundschaftsanfrage, Long> {

    @Override
    @EntityGraph(attributePaths = {"absender.profil", "empfaenger.profil"})
    Optional<Freundschaftsanfrage> findById(Long id);

    @EntityGraph(attributePaths = {"absender.profil", "empfaenger.profil"})
    List<Freundschaftsanfrage> findByEmpfaengerAndStatus(
            User empfaenger,
            Anfragestatus status
    );

    @EntityGraph(attributePaths = {"absender.profil", "empfaenger.profil"})
    List<Freundschaftsanfrage> findByAbsenderAndStatus(
            User absender,
            Anfragestatus status
    );

    boolean existsByAbsenderAndEmpfaengerAndStatus(
            User absender,
            User empfaenger,
            Anfragestatus status
    );

    @Modifying
    @Query("""
            delete from Freundschaftsanfrage a
            where a.absender.id = :userId
               or a.empfaenger.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
