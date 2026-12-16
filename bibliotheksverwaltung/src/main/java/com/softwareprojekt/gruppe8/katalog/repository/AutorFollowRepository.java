package com.softwareprojekt.gruppe8.katalog.repository;

import com.softwareprojekt.gruppe8.katalog.entity.AutorFollow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Set;

/**
 * AutorFollowRepository ist ein Repository-Interface, das die CRUD-Operationen für die AutorFollow-Entität bereitstellt.
 * 
 * @author Marco Mijatovic
 */

public interface AutorFollowRepository extends JpaRepository<AutorFollow, Long> {
    boolean existsByUserIdAndAutorId(Long userId, Long autorId);
    long countByAutorId(Long autorId);
    void deleteByUserIdAndAutorId(Long userId, Long autorId);
    void deleteAllByUser_Id(Long userId);

    @Query("SELECT af.autor.id FROM AutorFollow af WHERE af.user.id = :userId")
    Set<Long> findAutorIdsByUserId(@Param("userId") Long userId);
}
