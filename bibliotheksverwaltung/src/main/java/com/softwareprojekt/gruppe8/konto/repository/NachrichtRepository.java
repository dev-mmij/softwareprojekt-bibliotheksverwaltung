package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NachrichtRepository extends JpaRepository<Nachricht, Long> {

    @EntityGraph(attributePaths = {"absender", "empfaenger"})
    List<Nachricht> findByAbsenderAndEmpfaengerOrAbsenderAndEmpfaengerOrderByGesendetAmAsc(
            User absender1,
            User empfaenger1,
            User absender2,
            User empfaenger2
    );

    long countByAbsenderAndEmpfaengerAndGelesenFalse(
            User absender,
            User empfaenger
    );

    List<Nachricht> findByAbsenderAndEmpfaengerAndGelesenFalse(
            User absender,
            User empfaenger
    );
}