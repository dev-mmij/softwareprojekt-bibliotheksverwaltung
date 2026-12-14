package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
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
 * Testet die eigenen Abfragen des {@link FreundschaftRepository}.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class FreundschaftRepositoryTest {
    @Autowired
    private FreundschaftRepository freundschaftRepository;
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

    private User nutzerOhneProfil(String email) {
        Rolle rolle = rolleRepository.findByName(RoleType.USER)
                .orElseGet(() -> rolleRepository.save(new Rolle(RoleType.USER, "Nutzer")));
        User user = new User();
        user.setEmail(email);
        user.setHashedPassword("hash");
        user.setRolle(rolle);
        return userRepository.save(user);
    }

    private Freundschaft freundschaft(User a, User b) {
        Freundschaft f = new Freundschaft();
        f.setNutzer1(a);
        f.setNutzer2(b);
        f.setSeit(LocalDateTime.now());
        return freundschaftRepository.save(f);
    }

    @Test
    void sindBefreundetErkenntBeideRichtungen() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        freundschaft(a, b);

        assertTrue(freundschaftRepository.sindBefreundet(a.getId(), b.getId()));
        assertTrue(freundschaftRepository.sindBefreundet(b.getId(), a.getId()));
    }

    @Test
    void sindBefreundetIstFalseFuerDritte() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        User c = nutzer("c@example.com", "C");
        freundschaft(a, b);

        assertFalse(freundschaftRepository.sindBefreundet(a.getId(), c.getId()));
    }

    @Test
    void findeMitProfilLaedtAuchFreundeOhneProfil() {
        User a = nutzer("a@example.com", "A");
        User ohneProfil = nutzerOhneProfil("ohneprofil@example.com");
        freundschaft(a, ohneProfil);

        entityManager.flush();
        entityManager.clear();

        User geladen = userRepository.findByEmailIgnoreCase("a@example.com").orElseThrow();
        List<Freundschaft> gefunden = freundschaftRepository.findeMitProfil(geladen);

        assertEquals(1, gefunden.size(),
                "Ein Freund ohne Profil darf durch den left join nicht fehlen");
    }

    @Test
    void loescheFreundschaftEntferntNurDieEinePaarung() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        User c = nutzer("c@example.com", "C");
        freundschaft(a, b);
        freundschaft(a, c);

        int geloescht = freundschaftRepository.loescheFreundschaft(a.getId(), b.getId());

        assertEquals(1, geloescht);
        assertEquals(1, freundschaftRepository.findByNutzer1OrNutzer2(a, a).size(),
                "Die Freundschaft zu C muss erhalten bleiben");
    }

    @Test
    void loescheFreundschaftTrifftAuchDieUmgekehrteReihenfolge() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");
        freundschaft(b, a);

        assertEquals(1, freundschaftRepository.loescheFreundschaft(a.getId(), b.getId()));
        assertTrue(freundschaftRepository.findByNutzer1OrNutzer2(a, a).isEmpty());
    }

    @Test
    void loescheFreundschaftLiefertNullOhnePaarung() {
        User a = nutzer("a@example.com", "A");
        User b = nutzer("b@example.com", "B");

        assertEquals(0, freundschaftRepository.loescheFreundschaft(a.getId(), b.getId()));
    }
}
