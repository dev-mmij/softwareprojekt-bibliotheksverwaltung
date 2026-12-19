package com.softwareprojekt.gruppe8.empfehlung.repository;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Speichert und lädt und löscht die Empfehlungen der Benutzer.
 *
 * @author Niklas Prell
 */
public interface EmpfehlungRepository extends ListCrudRepository<Empfehlung, Long> {

    List<Empfehlung> findAllByBenutzer(User benutzer);

    /**
     * Lädt die neueste Empfehlung eines Benutzers, also die mit der höchsten Position.
     *
     * @param benutzer Benutzer, dessen Empfehlung geladen wird
     * @return neueste Empfehlung (leer, wenn es noch keine gibt)
     */
    Optional<Empfehlung> findTopByBenutzerOrderByPositionDesc(User benutzer);

    List<Empfehlung> findTop10ByBenutzerOrderByPositionDesc(User benutzer);

    /**
     * Lädt eine Empfehlung und alle danach erzeugten Empfehlungen eines Benutzers.
     *
     * @param benutzer     Benutzer, dessen Empfehlungen geladen werden
     * @param empfehlungId ID der Empfehlung, bei der begonnen wird
     * @return Empfehlungen in aufsteigender Reihenfolge ihrer Position
     */
    List<Empfehlung> findAllByBenutzerAndEmpfehlungIdGreaterThanEqualOrderByPosition(User benutzer, Long empfehlungId);

    /**
     * Löscht alle Empfehlungen eines Benutzers mit einer einzigen Abfrage, statt jede Empfehlung
     * einzeln zu laden und zu löschen.
     *
     * @param benutzer Benutzer, dessen Empfehlungen gelöscht werden
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Empfehlung e where e.benutzer = :benutzer")
    void deleteAllByBenutzer(@Param("benutzer") User benutzer);

}
