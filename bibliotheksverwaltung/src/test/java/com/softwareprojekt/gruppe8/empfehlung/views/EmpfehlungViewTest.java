package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsfeedbackRepository;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungService;
import com.softwareprojekt.gruppe8.empfehlung.service.LieblingsgenreService;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testet die Empfehlungsseite zusammen mit den Services und der Datenbank.
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class EmpfehlungViewTest {
    @Autowired
    private EmpfehlungService empfehlungService;
    @Autowired
    private LieblingsgenreService lieblingsgenreService;
    @Autowired
    private EmpfehlungRepository empfehlungRepository;
    @Autowired
    private EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository;
    @Autowired
    private BuchRepository buchRepository;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;

    // Merken der aktuell geöffneten UI
    private final UI ui = new UI();
    private User benutzer;
    private Buch buch;

    @BeforeEach
    void setUp() {
        UI.setCurrent(ui);

        Genre genre = new Genre();
        genre.setBezeichnung("Test-Genre");
        genreRepository.save(genre);

        buch = new Buch();
        buch.setTitel("ES");
        buch.setGenres(Set.of(genre));
        buch.setAutoren(Set.of());
        buchRepository.save(buch);

        Rolle rolle = rolleRepository.findAll().stream()
                .findFirst()
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.values()[0], "Testrolle")));
        benutzer = new User();
        benutzer.setEmail("user@test.de");
        benutzer.setHashedPassword("test");
        benutzer.setRolle(rolle);
        userRepository.save(benutzer);

        // Mit Lieblingsgenre und gespeicherter Empfehlung zeigt die View direkt genau diese eine Karte an
        lieblingsgenreService.speichereLieblingsgenres(benutzer, Set.of(genre.getId()));
        empfehlungRepository.save(new Empfehlung(benutzer, buch, "Test", 0.0, 1, false));
    }

    @AfterEach
    void cleanUp() {
        UI.setCurrent(null);
    }

    /**
     * Erzeugt die Empfehlungsseite für einen Benutzer, ohne dass ein echter Login nötig ist.
     *
     * @param angemeldeterBenutzer angemeldeter Benutzer oder leer, wenn niemand angemeldet ist
     * @return erzeugte View
     */
    private EmpfehlungView erzeugeView(Optional<User> angemeldeterBenutzer) {
        AuthenticatedUser authenticatedUser = new AuthenticatedUser(null, null) {
            @Override
            public Optional<User> get() {
                return angemeldeterBenutzer;
            }
        };
        return new EmpfehlungView(empfehlungService, lieblingsgenreService, authenticatedUser);
    }

    /**
     * Sammelt eine Komponente und alle darin enthaltenen Komponenten.
     *
     * @param komponente Komponente, bei der begonnen wird
     * @return alle gefundenen Komponenten
     */
    private List<Component> alleKomponenten(Component komponente) {
        List<Component> gefunden = new ArrayList<>();
        gefunden.add(komponente);
        komponente.getChildren().forEach(kind -> gefunden.addAll(alleKomponenten(kind)));
        return gefunden;
    }

    private long anzahlKarten(EmpfehlungView view) {
        return alleKomponenten(view).stream().filter(k -> k instanceof Empfehlungskarte).count();
    }

    @Test
    void zeigtGespeicherteEmpfehlungAlsKarte() {
        EmpfehlungView view = erzeugeView(Optional.of(benutzer));
        assertEquals(1, anzahlKarten(view));
    }

    @Test
    void ohneAnmeldungWerdenKeineKartenAngezeigt() {
        EmpfehlungView view = erzeugeView(Optional.empty());
        assertEquals(0, anzahlKarten(view));
    }

    @Test
    void klickAufDaumenHochSpeichertFeedback() {
        EmpfehlungView view = erzeugeView(Optional.of(benutzer));

        for (Component komponente : alleKomponenten(view)) {
            if (komponente instanceof Button button && button.hasClassName("daumen-hoch")) {
                button.click();
            }
        }

        assertEquals(Feedback.LIKE,
                empfehlungsfeedbackRepository.findByBenutzerAndBuch(benutzer, buch).orElseThrow().getFeedback());
    }
}