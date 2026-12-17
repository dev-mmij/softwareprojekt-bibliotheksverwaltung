package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.Set;

/**
 * Datenzugriff fuer Stummschaltungen.
 */
public interface StummschaltungRepository
        extends JpaRepository<Stummschaltung, Long> {

    boolean existsByNutzer_IdAndFreund_Id(Long nutzerId, Long freundId);

    boolean existsByNutzer_Id(Long nutzerId);

    Optional<Stummschaltung> findByNutzer_IdAndFreund_Id(
            Long nutzerId, Long freundId);

    /**
     * IDs der Stummgeschalteten Freunde
     */
    @Query("""
            select s.freund.id
            from Stummschaltung s
            where s.nutzer.id = :nutzerId
              and s.freund.id in :freundIds
            """)
    Set<Long> findeStummgeschalteteIds(
            @Param("nutzerId") Long nutzerId,
            @Param("freundIds") Collection<Long> freundIds
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Stummschaltung s
            where s.nutzer.id = :userId or s.freund.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
