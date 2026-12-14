package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die eigenen Abfragen des {@link FreundschaftsanfrageRepository}.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class FreundschaftsanfrageRepositoryTest {
    @Autowired
    private FreundschaftsanfrageRepository anfrageRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private RolleRepository rolleRepository;
    @Autowired
    private EntityManager entityManager;

    private User nutzer(String email, String anzeigename) {
        Rolle rolle = rolleRepository.findByName(RoleType.USER)
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.USER, "Nutzer")));
        User user = new User();
        user.setEmail(email);
        user.setHashedPassword("hash");
        user.setRolle(rolle);
        user.setProfil(new Profil(null, anzeigename, null, null, null, null));
        return userRepository.save(user);
    }

    private Freundschaftsanfrage anfrage(User absender, User empfaenger, Anfragestatus status) {
        Freundschaftsanfrage a = new Freundschaftsanfrage();
        a.setAbsender(absender);
        a.setEmpfaenger(empfaenger);
        a.setStatus(status);
        a.setAnfragedatum(LocalDateTime.now());
        return anfrageRepository.save(a);
    }

    @Test
    void findeEingehendeMitProfilLiefertNurOffeneAnDenEmpfaenger() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        User c = nutzer("c@example.com", "C");
        anfrage(a, b, Anfragestatus.AUSSTEHEND);
        anfrage(c, b, Anfragestatus.ABGELEHNT);

        entityManager.flush();
        entityManager.clear();

        User geladen = userRepository.findByEmailIgnoreCase("b@example.com").orElseThrow();
        List<Freundschaftsanfrage> eingehend =
                anfrageRepository.findeEingehendeMitProfil(geladen, Anfragestatus.AUSSTEHEND);

        assertEquals(1, eingehend.size());
        assertEquals("a@example.com", eingehend.get(0).getAbsender().getEmail());
    }

    @Test
    void findeAusgehendeMitProfilLiefertNurEigeneOffene() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        User c = nutzer("c@example.com", "C");
        anfrage(a, b, Anfragestatus.AUSSTEHEND);
        anfrage(a, c, Anfragestatus.ANGENOMMEN);

        entityManager.flush();
        entityManager.clear();

        User geladen = userRepository.findByEmailIgnoreCase("a@example.com").orElseThrow();
        List<Freundschaftsanfrage> ausgehend =
                anfrageRepository.findeAusgehendeMitProfil(geladen, Anfragestatus.AUSSTEHEND);

        assertEquals(1, ausgehend.size());
        assertEquals("b@example.com", ausgehend.get(0).getEmpfaenger().getEmail());
    }

    @Test
    void countByEmpfaengerAndStatusZaehltNurOffene() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        anfrage(a, b, Anfragestatus.AUSSTEHEND);
        anfrage(a, b, Anfragestatus.AUSSTEHEND);

        assertEquals(2L, anfrageRepository.countByEmpfaengerAndStatus(b, Anfragestatus.AUSSTEHEND));
        assertEquals(0L, anfrageRepository.countByEmpfaengerAndStatus(b, Anfragestatus.ABGELEHNT));
    }

    @Test
    void countByAbsenderAndStatusZaehltNurOffene() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        anfrage(a, b, Anfragestatus.AUSSTEHEND);

        assertEquals(1L, anfrageRepository.countByAbsenderAndStatus(a, Anfragestatus.AUSSTEHEND));
        assertEquals(0L, anfrageRepository.countByAbsenderAndStatus(a, Anfragestatus.ANGENOMMEN));
    }

    @Test
    void existsByAbsenderAndEmpfaengerAndStatusIstRichtungsabhaengig() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        anfrage(a, b, Anfragestatus.AUSSTEHEND);

        assertTrue(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                a, b, Anfragestatus.AUSSTEHEND));
        assertFalse(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                        b, a, Anfragestatus.AUSSTEHEND),
                "Die Gegenrichtung darf nicht als offen gelten");
    }
}
