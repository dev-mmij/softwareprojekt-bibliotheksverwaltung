package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die eigenen Abfragen des {@link NachrichtRepository}.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class NachrichtRepositorytest {
    @Autowired
    private NachrichtRepository nachrichtRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;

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

    @Test
    void findeUnterhaltungLiefertBeideRichtungenInZeitreihenfolge() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "erste"));
        nachrichtRepository.save(new Nachricht(b, a, "zweite"));
        nachrichtRepository.save(new Nachricht(a, b, "dritte"));

        List<Nachricht> unterhaltung =
                nachrichtRepository.findeUnterhaltung(a.getId(), b.getId());

        assertEquals(3, unterhaltung.size());
        assertEquals("erste", unterhaltung.get(0).getInhalt());
        assertEquals("dritte", unterhaltung.get(2).getInhalt());
    }

    @Test
    void findeUnterhaltungLiefertLeerOhneNachrichten() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");

        assertTrue(nachrichtRepository.findeUnterhaltung(a.getId(), b.getId()).isEmpty());
    }

    @Test
    void findeUnterhaltungBeruehrtKeineDritten() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        User c = nutzer("c@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "zwischen A und B"));
        nachrichtRepository.save(new Nachricht(a, c, "zwischen A und C"));

        List<Nachricht> unterhaltung =
                nachrichtRepository.findeUnterhaltung(a.getId(), b.getId());

        assertEquals(1, unterhaltung.size());
        assertEquals("zwischen A und B", unterhaltung.get(0).getInhalt());
    }

    @Test
    void zaehleUngeleseneZaehltNurDieEineRichtung() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "ungelesen"));
        nachrichtRepository.save(new Nachricht(b, a, "andere Richtung"));

        assertEquals(1L, nachrichtRepository.zaehleUngelesene(b.getId(), a.getId()));
        assertEquals(1L, nachrichtRepository.zaehleUngelesene(a.getId(), b.getId()));
    }

    @Test
    void zaehleUngeleseneIgnoriertGelesene() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        Nachricht gelesen = new Nachricht(a, b, "gelesen");
        gelesen.setGelesen(true);
        nachrichtRepository.save(gelesen);

        assertEquals(0L, nachrichtRepository.zaehleUngelesene(b.getId(), a.getId()));
    }

    @Test
    void markiereGelesenAendertNurDieRichtungAbsenderZuEmpfaenger() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "ungelesen"));
        nachrichtRepository.save(new Nachricht(b, a, "bleibt ungelesen"));

        int geaendert = nachrichtRepository.markiereGelesen(b.getId(), a.getId());

        assertEquals(1, geaendert);
        assertEquals(0L, nachrichtRepository.zaehleUngelesene(b.getId(), a.getId()));
        assertEquals(1L, nachrichtRepository.zaehleUngelesene(a.getId(), b.getId()),
                "Die Gegenrichtung darf nicht verändert werden");
    }

    @Test
    void markiereGelesenLiefertNullOhnePassendeNachrichten() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");

        assertEquals(0, nachrichtRepository.markiereGelesen(b.getId(), a.getId()),
                "Ohne Nachrichten darf nichts geändert werden");
    }

    @Test
    void markiereGelesenIstIdempotent() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "einmal"));

        assertEquals(1, nachrichtRepository.markiereGelesen(b.getId(), a.getId()));
        assertEquals(0, nachrichtRepository.markiereGelesen(b.getId(), a.getId()),
                "Ein zweiter Aufruf darf nichts mehr ändern");
    }

    @Test
    void zaehleUngeleseneGruppiertLiefertEineZeileJeAbsender() {
        User empfaenger = nutzer("emp@example.com");
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, empfaenger, "1"));
        nachrichtRepository.save(new Nachricht(a, empfaenger, "2"));
        nachrichtRepository.save(new Nachricht(b, empfaenger, "3"));

        List<Object[]> zeilen = nachrichtRepository.zaehleUngeleseneGruppiert(
                empfaenger.getId(), List.of(a.getId(), b.getId()));

        assertEquals(2, zeilen.size());
    }

    @Test
    void zaehleUngeleseneGruppiertLaesstAbsenderOhneUngeleseneWeg() {
        User empfaenger = nutzer("emp@example.com");
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        nachrichtRepository.save(new Nachricht(a, empfaenger, "1"));

        List<Object[]> zeilen = nachrichtRepository.zaehleUngeleseneGruppiert(
                empfaenger.getId(), List.of(a.getId(), b.getId()));

        assertEquals(1, zeilen.size(),
                "Absender ohne ungelesene Nachrichten fehlen in der Ergebnismenge");
        assertEquals(a.getId(), zeilen.get(0)[0]);
        assertEquals(1L, ((Number) zeilen.get(0)[1]).longValue());
    }

    @Test
    void loescheAlleVonNutzerEntferntBeideRichtungen() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        User c = nutzer("c@example.com");
        nachrichtRepository.save(new Nachricht(a, b, "von A an B"));
        nachrichtRepository.save(new Nachricht(b, a, "von B an A"));
        nachrichtRepository.save(new Nachricht(b, c, "zwischen B und C"));

        int geloescht = nachrichtRepository.loescheAlleVonNutzer(b.getId());

        assertEquals(3, geloescht, "Beide Richtungen des Nutzers B müssen weg sein");
        assertTrue(nachrichtRepository.findeUnterhaltung(a.getId(), b.getId()).isEmpty());
    }

    @Test
    void loescheAlleVonNutzerLiefertNullOhneNachrichten() {
        User a = nutzer("a@example.com");

        assertEquals(0, nachrichtRepository.loescheAlleVonNutzer(a.getId()));
    }
}
