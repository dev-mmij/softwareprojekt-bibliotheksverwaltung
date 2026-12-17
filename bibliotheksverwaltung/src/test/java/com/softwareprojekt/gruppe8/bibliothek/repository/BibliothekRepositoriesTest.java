package com.softwareprojekt.gruppe8.bibliothek.repository;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.entity.Wunschlisteneintrag;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

// Integrationstests für die drei Repositories der Bibliothek.
// Läuft mit echter H2-Testdatenbank (nicht Neon), nach jedem Test wird alles zurückgerollt.
@SpringBootTest
@Transactional
class BibliothekRepositoriesTest {

    @Autowired
    private BibliothekseintragRepository eintragRepository;
    @Autowired
    private RegalRepository regalRepository;
    @Autowired
    private WunschlisteneintragRepository wunschlisteRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;
    @Autowired
    private BuchRepository buchRepository;

    private User anna;
    private User bert;
    private Buch faust;
    private Buch prozess;
    private Buch rose;

    @BeforeEach
    void testdatenAnlegen() {
        anna = nutzer("anna@example.com");
        bert = nutzer("bert@example.com");
        faust = buch("Faust");
        prozess = buch("Der Prozess");
        rose = buch("Der Name der Rose");
    }

    // ==================== BibliothekseintragRepository ====================

    @Test
    void findBuchIdsByBenutzer_liefertNurBuecherDiesesBenutzers() {
        eintrag(anna, faust, null, null);
        eintrag(anna, prozess, null, null);
        eintrag(bert, rose, null, null);

        Set<Long> ids = eintragRepository.findBuchIdsByBenutzer(anna);

        assertEquals(Set.of(faust.getId(), prozess.getId()), ids);
    }

    @Test
    void readlistAbfrage_nurMoechteIchLesen_sortiertNachPosition() {
        eintrag(anna, faust, Lesestatus.MOECHTE_ICH_LESEN, 2);
        eintrag(anna, prozess, Lesestatus.MOECHTE_ICH_LESEN, 1);
        eintrag(anna, rose, Lesestatus.GELESEN, null);

        List<Bibliothekseintrag> readlist = eintragRepository
                .findByBenutzerAndLesestatusOrderByReadlistPositionAsc(anna, Lesestatus.MOECHTE_ICH_LESEN);

        // Platz 1 zuerst, das gelesene Buch gehört nicht dazu
        assertEquals(List.of("Der Prozess", "Faust"),
                readlist.stream().map(e -> e.getBuch().getTitel()).toList());
    }

    @Test
    void countByBenutzerAndLesestatus_zaehltNurPassendenStatus() {
        eintrag(anna, faust, Lesestatus.MOECHTE_ICH_LESEN, 1);
        eintrag(anna, prozess, Lesestatus.MOECHTE_ICH_LESEN, 2);
        eintrag(anna, rose, Lesestatus.GELESEN, null);

        assertEquals(2, eintragRepository.countByBenutzerAndLesestatus(anna, Lesestatus.MOECHTE_ICH_LESEN));
    }

    @Test
    void existsByBenutzerAndBuch_unterscheidetBenutzer() {
        eintrag(anna, faust, null, null);

        assertTrue(eintragRepository.existsByBenutzerAndBuch(anna, faust));
        assertFalse(eintragRepository.existsByBenutzerAndBuch(bert, faust));
    }

    @Test
    void gleichesBuchZweimalInDerBibliothek_wirdVonDerDatenbankAbgelehnt() {
        eintrag(anna, faust, null, null);

        Bibliothekseintrag doppelt = new Bibliothekseintrag();
        doppelt.setBenutzer(anna);
        doppelt.setBuch(faust);
        doppelt.setHinzugefuegtAm(LocalDate.now());

        // Unique-Constraint (benutzer_id, buch_id) greift als letzte Sicherung
        assertThrows(DataIntegrityViolationException.class, () -> eintragRepository.saveAndFlush(doppelt));
    }

    // ==================== RegalRepository ====================

    @Test
    void existsByBenutzerAndNameIgnoreCase_findetNamenUnabhaengigVonSchreibweise() {
        regal(anna, "Klassiker");

        assertTrue(regalRepository.existsByBenutzerAndNameIgnoreCase(anna, "KLASSIKER"));
        assertFalse(regalRepository.existsByBenutzerAndNameIgnoreCase(bert, "Klassiker"));
    }

    @Test
    void findByBenutzerOrderByNameAsc_sortiertAlphabetisch() {
        regal(anna, "Uni");
        regal(anna, "Klassiker");
        regal(anna, "Fantasy");
        regal(bert, "Bert sein Regal");

        List<String> namen = regalRepository.findByBenutzerOrderByNameAsc(anna).stream()
                .map(Regal::getName)
                .toList();

        assertEquals(List.of("Fantasy", "Klassiker", "Uni"), namen);
    }

    @Test
    void findWithEintraegeById_laedtDieBuecherImRegalMit() {
        Regal regal = regal(anna, "Klassiker");
        regal.getEintraege().add(eintrag(anna, faust, null, null));
        regal.getEintraege().add(eintrag(anna, prozess, null, null));

        Optional<Regal> geladen = regalRepository.findWithEintraegeById(regal.getId());

        assertTrue(geladen.isPresent());
        assertEquals(2, geladen.get().getEintraege().size());
    }

    // ==================== WunschlisteneintragRepository ====================

    @Test
    void wunschliste_findBuchIdsByBenutzer_liefertNurEigeneWuensche() {
        wunsch(anna, faust, LocalDate.now());
        wunsch(bert, rose, LocalDate.now());

        assertEquals(Set.of(faust.getId()), wunschlisteRepository.findBuchIdsByBenutzer(anna));
    }

    @Test
    void wunschliste_neuesteWuenscheZuerst() {
        wunsch(anna, faust, LocalDate.of(2026, 10, 1));
        wunsch(anna, rose, LocalDate.of(2026, 12, 1));

        List<String> titel = wunschlisteRepository.findByBenutzerOrderByHinzugefuegtAmDesc(anna).stream()
                .map(w -> w.getBuch().getTitel())
                .toList();

        assertEquals(List.of("Der Name der Rose", "Faust"), titel);
    }

    @Test
    void deleteByBenutzerAndBuch_loeschtNurDiesenWunsch() {
        wunsch(anna, faust, LocalDate.now());
        wunsch(anna, rose, LocalDate.now());

        wunschlisteRepository.deleteByBenutzerAndBuch(anna, faust);

        assertEquals(Set.of(rose.getId()), wunschlisteRepository.findBuchIdsByBenutzer(anna));
    }

    // ==================== Hilfsmethoden zum Anlegen von Testdaten ====================

    // legt einen Testnutzer an (so wie in Fabians Repository-Tests)
    private User nutzer(String email) {
        Rolle rolle = rolleRepository.findByName(RoleType.USER)
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.USER, "Nutzer")));
        User user = new User();
        user.setEmail(email);
        user.setHashedPassword("hash");
        user.setRolle(rolle);
        user.setProfil(new Profil(null, email, null, null, null, null));
        return userRepository.save(user);
    }

    private Buch buch(String titel) {
        Buch buch = new Buch();
        buch.setTitel(titel);
        return buchRepository.save(buch);
    }

    private Bibliothekseintrag eintrag(User benutzer, Buch buch, Lesestatus status, Integer position) {
        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        eintrag.setBenutzer(benutzer);
        eintrag.setBuch(buch);
        eintrag.setLesestatus(status);
        eintrag.setReadlistPosition(position);
        eintrag.setHinzugefuegtAm(LocalDate.now());
        return eintragRepository.save(eintrag);
    }

    private Regal regal(User benutzer, String name) {
        Regal regal = new Regal();
        regal.setBenutzer(benutzer);
        regal.setName(name);
        regal.setErstelltAm(LocalDate.now());
        return regalRepository.save(regal);
    }

    private Wunschlisteneintrag wunsch(User benutzer, Buch buch, LocalDate datum) {
        Wunschlisteneintrag wunsch = new Wunschlisteneintrag();
        wunsch.setBenutzer(benutzer);
        wunsch.setBuch(buch);
        wunsch.setHinzugefuegtAm(datum);
        return wunschlisteRepository.save(wunsch);
    }
}