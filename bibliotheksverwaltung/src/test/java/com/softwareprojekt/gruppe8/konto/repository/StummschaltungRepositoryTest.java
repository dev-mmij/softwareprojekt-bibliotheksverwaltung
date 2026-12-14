package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die eigenen Abfragen des {@link StummschaltungRepository}. Die
 * Stummschaltung ist gerichtet, deshalb prüfen die Tests beide Richtungen.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class StummschaltungRepositoryTest {
    @Autowired
    private StummschaltungRepository stummschaltungRepository;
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
    void stummschaltungIstGerichtet() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        stummschaltungRepository.save(new Stummschaltung(a, b));

        assertTrue(stummschaltungRepository.existsByNutzer_IdAndFreund_Id(a.getId(), b.getId()));
        assertFalse(stummschaltungRepository.existsByNutzer_IdAndFreund_Id(b.getId(), a.getId()));
    }

    @Test
    void findByNutzerIdAndFreundIdFindetDenEintrag() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        stummschaltungRepository.save(new Stummschaltung(a, b));

        assertTrue(stummschaltungRepository
                .findByNutzer_IdAndFreund_Id(a.getId(), b.getId()).isPresent());
        assertTrue(stummschaltungRepository
                .findByNutzer_IdAndFreund_Id(b.getId(), a.getId()).isEmpty());
    }

    @Test
    void findeStummgeschalteteIdsLiefertNurDieUebergebenenKandidaten() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        User c = nutzer("c@example.com");
        stummschaltungRepository.save(new Stummschaltung(a, b));
        stummschaltungRepository.save(new Stummschaltung(a, c));

        assertEquals(Set.of(b.getId()),
                stummschaltungRepository.findeStummgeschalteteIds(
                        a.getId(), List.of(b.getId())));
    }

    @Test
    void findeStummgeschalteteIdsLiefertLeereMengeOhneTreffer() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");

        assertTrue(stummschaltungRepository.findeStummgeschalteteIds(
                a.getId(), List.of(b.getId())).isEmpty());
    }

    @Test
    void loescheAlleVonNutzerEntferntBeideRichtungenDerStummschaltung() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        stummschaltungRepository.save(new Stummschaltung(a, b));

        int geloescht = stummschaltungRepository.loescheAlleVonNutzer(b.getId());

        assertEquals(1, geloescht, "Auch die Stummschaltung gegen B muss weg sein");
        assertFalse(stummschaltungRepository.existsByNutzer_IdAndFreund_Id(a.getId(), b.getId()));
    }
}
