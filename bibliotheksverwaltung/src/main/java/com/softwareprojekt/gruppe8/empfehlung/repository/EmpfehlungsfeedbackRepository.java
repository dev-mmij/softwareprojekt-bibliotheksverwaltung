package com.softwareprojekt.gruppe8.empfehlung.repository;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlungsfeedback;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Speichert und lädt das Feedback der Benutzer zu empfohlenen Büchern.
 *
 * @author Niklas Prell
 */
public interface EmpfehlungsfeedbackRepository extends ListCrudRepository<Empfehlungsfeedback, Long> {

    List<Empfehlungsfeedback> findAllByBenutzer(User benutzer);

    Optional<Empfehlungsfeedback> findByBenutzerAndBuch(User benutzer, Buch buch);

    /**
     * Löscht das gesamte Feedback eines Benutzers
     *
     * @param benutzer Benutzer, dessen Feedback gelöscht wird
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from Empfehlungsfeedback f where f.benutzer = :benutzer")
    void deleteAllByBenutzer(@Param("benutzer") User benutzer);
}
