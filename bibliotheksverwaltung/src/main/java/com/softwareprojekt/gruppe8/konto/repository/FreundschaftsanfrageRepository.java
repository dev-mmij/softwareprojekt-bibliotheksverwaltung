package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Datenzugriff fuer Freundschaftsanfragen.
 *
 * <p>Fuer die Anzeige laden die beiden {@code ...MitProfil}-Methoden die
 * Gegenpartei samt Profil in derselben Abfrage. Das ist noetig, weil
 * {@code spring.jpa.open-in-view=false} gesetzt ist: die Session ist beim
 * Rendern zu, ein nachtraegliches Laden des Profils wuerde mit
 * "Could not initialize proxy" abbrechen.</p>
 */
public interface FreundschaftsanfrageRepository
        extends JpaRepository<Freundschaftsanfrage, Long> {

    List<Freundschaftsanfrage> findByEmpfaengerAndStatus(
            User empfaenger, Anfragestatus status
    );

    List<Freundschaftsanfrage> findByAbsenderAndStatus(
            User absender, Anfragestatus status
    );

    boolean existsByAbsenderAndEmpfaengerAndStatus(
            User absender, User empfaenger, Anfragestatus status
    );

    /**
     * Anzahl statt Liste: fuer die Beschriftung des Umschalters reicht die
     * Zahl, die Anfrage-Objekte werden nicht gebraucht.
     */
    long countByEmpfaengerAndStatus(User empfaenger, Anfragestatus status);

    long countByAbsenderAndStatus(User absender, Anfragestatus status);

    /**
     * Empfangene offene Anfragen, jeweils mit Absender und dessen Profil.
     */
    @Query("""
            select a
            from Freundschaftsanfrage a
            join fetch a.absender ab
            left join fetch ab.profil
            where a.empfaenger = :user
              and a.status = :status
            """)
    List<Freundschaftsanfrage> findeEingehendeMitProfil(
            @Param("user") User user,
            @Param("status") Anfragestatus status
    );

    /**
     * Gesendete offene Anfragen, jeweils mit Empfaenger und dessen Profil.
     */
    @Query("""
            select a
            from Freundschaftsanfrage a
            join fetch a.empfaenger em
            left join fetch em.profil
            where a.absender = :user
              and a.status = :status
            """)
    List<Freundschaftsanfrage> findeAusgehendeMitProfil(
            @Param("user") User user,
            @Param("status") Anfragestatus status
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Freundschaftsanfrage a
            where a.absender.id = :userId or a.empfaenger.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}
