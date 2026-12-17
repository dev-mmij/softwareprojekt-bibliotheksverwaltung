package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testet, dass beim Speichern der Lieblingsgenres mindestens ein gültiges Genre ausgewählt sein muss
 * und gültige Angaben gespeichert werden.
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class LieblingsgenreServiceTest {

    @Autowired
    private LieblingsgenreService lieblingsgenreService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;
    @Autowired
    private GenreRepository genreRepository;

    @Test
    void leereAuswahlWirdAbgelehnt() {
        User testUser = erzeugeBenutzer();

        // Ohne Lieblingsgenre könnten keine passenden ersten Empfehlungen erzeugt werden
        assertThrows(IllegalArgumentException.class,
                () -> lieblingsgenreService.speichereLieblingsgenres(testUser, Set.of()));
    }

    @Test
    void auswahlMitNurUnbekanntenGenresWirdAbgelehnt() {
        User testUser = erzeugeBenutzer();

        // Eine nicht existierende Genre-ID darf nicht zu einer leeren Auswahl führen
        assertThrows(IllegalArgumentException.class,
                () -> lieblingsgenreService.speichereLieblingsgenres(testUser, Set.of(-1L))); // -1 gibt es als Genre-ID nie
    }

    @Test
    void gueltigeAuswahlWirdGespeichert() {
        User testUser = erzeugeBenutzer();
        Genre fantasy = erzeugeGenre("Test-Fantasy");
        Genre krimi = erzeugeGenre("Test-Krimi");

        lieblingsgenreService.speichereLieblingsgenres(testUser, Set.of(fantasy.getId(), krimi.getId()));

        assertEquals(Set.of(fantasy.getId(), krimi.getId()), lieblingsgenreService.ladeLieblingsgenreIds(testUser));
    }

    /**
     * Legt einen Testbenutzer an. Verwendet eine vorhandene Rolle oder legt eine an,
     * falls die Testdatenbank noch keine Rollen enthält.
     *
     * @return gespeicherter Benutzer
     */
    private User erzeugeBenutzer() {
        Rolle rolle = rolleRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.values()[0], "Testrolle")));
        User neuerBenutzer = new User();
        neuerBenutzer.setEmail("anna@test.de");
        neuerBenutzer.setHashedPassword("test");
        neuerBenutzer.setRolle(rolle);
        return userRepository.save(neuerBenutzer);
    }

    /**
     * Legt ein Testgenre an.
     *
     * @param bezeichnung Bezeichnung des Genres
     * @return gespeichertes Genre
     */
    private Genre erzeugeGenre(String bezeichnung) {
        Genre genre = new Genre();
        genre.setBezeichnung(bezeichnung);
        return genreRepository.save(genre);
    }
}