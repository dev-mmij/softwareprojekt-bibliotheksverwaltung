package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Blockierung;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die abgeleiteten Abfragen des {@link BlockierungRepository}. Die
 * Blockierung ist gerichtet, deshalb prüfen die Tests beide Richtungen.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class BlockierungRepositoryTest {
    @Autowired
    private BlockierungRepository blockierungRepository;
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
    void blockierungExistiertInGenauEinerRichtung() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        blockierungRepository.save(new Blockierung(a, b));

        assertTrue(blockierungRepository.existsByBlockierenderAndBlockierter(a, b));
        assertFalse(blockierungRepository.existsByBlockierenderAndBlockierter(b, a),
                "Die Blockierung ist gerichtet");
    }

    @Test
    void blockierungFindetSichInBeidenRichtungen() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        blockierungRepository.save(new Blockierung(a, b));

        assertTrue(blockierungRepository
                .existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(a, b, b, a));
    }

    @Test
    void deleteByBlockierenderAndBlockierterEntferntNurDieEineRichtung() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        blockierungRepository.save(new Blockierung(a, b));

        blockierungRepository.deleteByBlockierenderAndBlockierter(b, a);

        assertTrue(blockierungRepository.existsByBlockierenderAndBlockierter(a, b),
                "Das Aufheben durch den falschen Nutzer darf nichts löschen");
    }

    @Test
    void deleteByBlockierenderAndBlockierterEntferntDieRichtige() {
        User a = nutzer("a@example.com");
        User b = nutzer("b@example.com");
        blockierungRepository.save(new Blockierung(a, b));

        blockierungRepository.deleteByBlockierenderAndBlockierter(a, b);

        assertFalse(blockierungRepository.existsByBlockierenderAndBlockierter(a, b));
    }
}
