package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.PasswortResetCode;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface PasswortResetCodeRepository
        extends JpaRepository<PasswortResetCode, Long> {

    Optional<PasswortResetCode> findFirstByUserAndVerwendetFalseOrderByIdDesc(User user);

    @Modifying
    @Query("delete from PasswortResetCode c where c.user = :user")
    void loescheAlleVon(User user);
}
