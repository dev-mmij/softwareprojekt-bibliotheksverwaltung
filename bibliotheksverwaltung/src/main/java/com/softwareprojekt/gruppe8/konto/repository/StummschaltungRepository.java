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
 *
 * <p>Die Feldnamen {@code nutzer} und {@code freund} sowie der Entitaetsname
 * {@code Stummschaltung} stammen aus euren bestehenden Methoden
 * ({@code existsByNutzer_IdAndFreund_Id}, {@code new Stummschaltung(...)}) und
 * sollten so stimmen. Falls die Assoziation anders heisst, nur den Pfad im
 * JPQL anpassen.</p>
 */
public interface StummschaltungRepository
        extends JpaRepository<Stummschaltung, Long> {

    boolean existsByNutzer_IdAndFreund_Id(Long nutzerId, Long freundId);

    boolean existsByNutzer_Id(Long nutzerId);

    Optional<Stummschaltung> findByNutzer_IdAndFreund_Id(
            Long nutzerId, Long freundId);

    /**
     * Sammelabfrage gegen das N+1: die stummgeschalteten Freunde des Nutzers
     * in einer Abfrage, gefiltert auf die uebergebene Kandidatenmenge.
     *
     * <p>Nur der Schluessel des Freundes wird selektiert, keine Entitaeten —
     * die Liste braucht allein die IDs.</p>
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
