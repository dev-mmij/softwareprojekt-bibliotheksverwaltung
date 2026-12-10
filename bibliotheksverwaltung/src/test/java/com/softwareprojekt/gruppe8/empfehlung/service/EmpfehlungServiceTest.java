package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet den {@link EmpfehlungService} zusammen mit der Datenbank
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class EmpfehlungServiceTest {
    @Autowired
    private EmpfehlungService empfehlungService;
    @Autowired
    private BuchRepository buchRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;
    @Autowired
    private AutorRepository autorRepository;

    private User benutzer;

    @BeforeEach
    void setUp() {
        Genre horror = genreRepository.findAll().stream()
                .filter(genre -> genre.getBezeichnung().equals("Horror"))
                .findFirst()
                .orElseGet(() -> {
                    Genre neuesGenre = new Genre();
                    neuesGenre.setBezeichnung("Horror");
                    return genreRepository.save(neuesGenre);
                });

        Autor king = new Autor();
        king.setName("King");
        autorRepository.save(king);

        for (String titel : List.of("ES", "Shining", "Carrie")) {
            Buch buch = new Buch();
            buch.setTitel(titel);
            buch.setGenres(Set.of(horror));
            buch.setAutoren(Set.of(king));
            buchRepository.save(buch);
        }
        benutzer = erzeugeBenutzer("anna");
    }

    /**
     * Legt einen Testbenutzer mit einer vorhandenen Rolle an.
     *
     * @param name Teil der E-Mail-Adresse, muss innerhalb eines Tests eindeutig sein
     * @return gespeicherter Benutzer
     */
    private User erzeugeBenutzer(String name) {
        Rolle rolle = rolleRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.values()[0], "Testrolle")));
        User neuerBenutzer = new User();
        neuerBenutzer.setEmail(name + "@test.de");
        neuerBenutzer.setHashedPassword("test");
        neuerBenutzer.setRolle(rolleRepository.findAll().getFirst());
        return userRepository.save(neuerBenutzer);
    }

    @Test
    void neueRundeWirdGespeichertUndBeimNaechstenOeffnenGeladen() {
        List<EmpfehlungDto> runde = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer);
        List<EmpfehlungDto> geladen = empfehlungService.ladeLetzteEmpfehlungen(benutzer);

        // Beim erneuten Öffnen der Seite soll genau die zuletzt erzeugte Runde in derselben Reihenfolge erscheinen
        assertFalse(runde.isEmpty());
        assertEquals(runde.stream().map(EmpfehlungDto::empfehlungId).toList(),
                geladen.stream().map(EmpfehlungDto::empfehlungId).toList());
    }

    @Test
    void feedbackWirdGespeichert() {
        EmpfehlungDto empfehlung = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer).getFirst();

        empfehlungService.speichereFeedback(empfehlung.empfehlungId(), Feedback.LIKE, benutzer);

        EmpfehlungDto geladen = empfehlungService.ladeLetzteEmpfehlungen(benutzer).stream()
                .filter(e -> e.empfehlungId().equals(empfehlung.empfehlungId()))
                .findFirst().orElseThrow();

        // Die Bewertung muss auch nach dem Neuladen aus der Datenbank erhalten bleiben
        assertEquals(Feedback.LIKE, geladen.feedback());
    }

    @Test
    void feedbackZuFremderEmpfehlungWirdAbgelehnt() {
        EmpfehlungDto empfehlung = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer).getFirst();
        User andererBenutzer = erzeugeBenutzer("emma");

        // Nur passender Benutzer kann Empfehlungen bewerten
        assertThrows(AccessDeniedException.class,
                () -> empfehlungService.speichereFeedback(empfehlung.empfehlungId(), Feedback.LIKE, andererBenutzer));
    }

    @Test
    void gespeichertesBuchWirdNichtMehrAngezeigt() {
        Long buchId = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer).getFirst().buchId();

        empfehlungService.speichereInBibliothek(benutzer, buchId);

        // Ein Buch aus der Bibliothek wird weder in der aktuellen noch in einer neuen Runde erneut empfohlen
        assertTrue(empfehlungService.ladeLetzteEmpfehlungen(benutzer).stream()
                .noneMatch(e -> e.buchId().equals(buchId)));
        assertTrue(empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer).stream()
                .noneMatch(e -> e.buchId().equals(buchId)));
    }

    @Test
    void zuruecksetzenLoeschtAlleEmpfehlungen() {
        empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer);

        empfehlungService.setzeVerlaufZurueck(benutzer);

        // Nach dem Zurücksetzen gibt es keine alte Runde mehr, die beim Öffnen angezeigt werden könnte
        assertTrue(empfehlungService.ladeLetzteEmpfehlungen(benutzer).isEmpty());
    }
}