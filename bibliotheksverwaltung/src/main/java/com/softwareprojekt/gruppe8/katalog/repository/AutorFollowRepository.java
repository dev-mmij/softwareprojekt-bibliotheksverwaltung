package com.softwareprojekt.gruppe8.katalog.repository;

import com.softwareprojekt.gruppe8.katalog.entity.AutorFollow;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutorFollowRepository extends JpaRepository<AutorFollow, Long> {
    boolean existsByUserIdAndAutorId(Long userId, Long autorId);
    long countByAutorId(Long autorId);
    void deleteByUserIdAndAutorId(Long userId, Long autorId);
}