package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface UserRepository
        extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @Override
    @EntityGraph(attributePaths = "profil")
    Optional<User> findById(Long id);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "profil")
    Optional<User> findByEmailIgnoreCase(String email);

    // @author Marco Mijatovic
    @EntityGraph(attributePaths = "profil")
    List<User> findByAutorVerifizierungStatus(AutorVerifizierungStatus status);
}
