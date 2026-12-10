package com.softwareprojekt.gruppe8.empfehlung.repository;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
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

    Optional<Empfehlung> findTopByBenutzerOrderByPositionDesc(User benutzer);

    List<Empfehlung> findAllByBenutzerAndBuch(User benutzer, Buch buch);

    List<Empfehlung> findTop10ByBenutzerOrderByPositionDesc(User benutzer);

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
