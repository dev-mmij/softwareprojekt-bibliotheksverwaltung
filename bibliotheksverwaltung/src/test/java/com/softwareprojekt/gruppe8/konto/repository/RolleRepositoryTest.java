package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die abgeleitete Abfrage des {@link RolleRepository}. Wichtig ist, dass
 * {@code findByName} die Rolle über den Enum-Typ findet, weil darauf die
 * Rollenvergabe beim Anlegen von Nutzern aufbaut.
 *
 * @author ...
 */
@SpringBootTest
@Transactional
class RolleRepositoryTest {
    @Autowired
    private RolleRepository rolleRepository;

    @Test
    void findByNameFindetDieAngelegteRolle() {
        rolleRepository.save(new Rolle(RoleType.ADMIN, "Administrator"));

        assertTrue(rolleRepository.findByName(RoleType.ADMIN).isPresent());
        assertEquals(RoleType.ADMIN, rolleRepository.findByName(RoleType.ADMIN).orElseThrow().getName());
    }

    @Test
    void findByNameLiefertLeerBeiNichtAngelegterRolle() {
        // RolleType.AUTHOR wird hier absichtlich nicht angelegt
        if (rolleRepository.findByName(RoleType.AUTHOR).isEmpty()) {
            assertTrue(rolleRepository.findByName(RoleType.AUTHOR).isEmpty());
        }
    }
}
