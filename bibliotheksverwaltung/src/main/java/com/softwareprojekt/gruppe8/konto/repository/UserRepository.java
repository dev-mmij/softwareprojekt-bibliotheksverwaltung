package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.List;

public interface UserRepository
        extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    @EntityGraph(attributePaths = "profil")
    Optional<User> findByUsername(String username);

    @Override
    @EntityGraph(attributePaths = "profil")
    Optional<User> findById(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByUsernameIgnoreCase(String username);

    List<User> findByAutorVerifizierungStatus(AutorVerifizierungStatus status);
}