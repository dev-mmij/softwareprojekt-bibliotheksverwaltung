package com.softwareprojekt.gruppe8.konto.entity;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die Standardwerte und die Getter/Setter des {@link User}.
 * Insbesondere wird abgesichert, dass ein {@code null}-Verifizierungsstatus
 * nie nach außen dringt.
 *
 * @author ...
 */
class UserTest {
    @Test
    void standardwerteSindSinnvollBelegt() {
        User user = new User();

        assertFalse(user.isGesperrt(), "Ein neuer Nutzer ist nicht gesperrt");
        assertEquals(AutorVerifizierungStatus.NONE, user.getAutorVerifizierungStatus());
        assertNull(user.getEmail());
        assertNull(user.getHashedPassword());
        assertNull(user.getProfil());
        assertNull(user.getRolle());
        assertNull(user.getAutor());
        assertTrue(user.getLieblingsgenres().isEmpty());
    }

    @Test
    void nullStatusWirdAlsNoneGeliefert() {
        User user = new User();
        user.setAutorVerifizierungStatus(null);

        assertEquals(AutorVerifizierungStatus.NONE, user.getAutorVerifizierungStatus());
    }

    @Test
    void getterUndSetterSpiegelnDieWerte() {
        User user = new User();
        user.setEmail(" test@example.com ");
        user.setHashedPassword("hash");
        user.setGesperrt(true);
        user.setAutorAntragName("Test-Autor");
        user.setAutorAntragBegruendung("Weil ich Buecher schreibe");

        assertEquals(" test@example.com ", user.getEmail());
        assertEquals("hash", user.getHashedPassword());
        assertTrue(user.isGesperrt());
        assertEquals("Test-Autor", user.getAutorAntragName());
        assertEquals("Weil ich Buecher schreibe", user.getAutorAntragBegruendung());
    }

    @Test
    void profilRolleUndAutorWerdenGesetzt() {
        User user = new User();
        Profil profil = new Profil(null, "maxi", "Max", "Mustermann", null, null);
        Rolle rolle = new Rolle(RoleType.AUTHOR, "Beschreibung");
        Autor autor = new Autor();

        user.setProfil(profil);
        user.setRolle(rolle);
        user.setAutor(autor);
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);

        assertSame(profil, user.getProfil());
        assertSame(rolle, user.getRolle());
        assertSame(autor, user.getAutor());
        assertEquals(AutorVerifizierungStatus.VERIFIED, user.getAutorVerifizierungStatus());
    }
}
