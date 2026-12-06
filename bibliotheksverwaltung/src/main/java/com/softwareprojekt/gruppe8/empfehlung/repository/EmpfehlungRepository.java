package com.softwareprojekt.gruppe8.empfehlung.repository;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;
import java.util.Optional;

/**
 * Speichert und lädt die Empfehlungen der Benutzer.
 *
 * @author Niklas Prell
 */
public interface EmpfehlungRepository extends ListCrudRepository<Empfehlung, Long> {

    List<Empfehlung> findAllByBenutzer(User benutzer);

    Optional<Empfehlung> findTopByBenutzerOrderByPositionDesc(User benutzer);

    List<Empfehlung> findAllByBenutzerAndBuch(User benutzer, Buch buch);

    List<Empfehlung> findTop10ByBenutzerOrderByPositionDesc(User benutzer);

    void deleteAllByBenutzer(User benutzer);

}
