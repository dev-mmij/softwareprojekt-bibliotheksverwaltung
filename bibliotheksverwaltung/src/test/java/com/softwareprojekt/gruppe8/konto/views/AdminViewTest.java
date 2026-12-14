package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die Filterregel der {@link AdminView}. Sie ist die einzige Stelle der
 * View, die ohne Oberfläche prüfbar ist.
 *
 * @author ...
 */
class AdminViewTest {

    private User nutzerMitEmail(String email) {
        User user = new User();
        user.setEmail(email);
        return user;
    }

    @Test
    void filterIgnoriertGrossKleinschreibung() {
        User user = nutzerMitEmail("Max@Example.com");

        assertTrue(AdminView.passtZumFilter(user, "max@"));
        assertTrue(AdminView.passtZumFilter(user, "example"));
    }

    @Test
    void filterFindetNurTeilzeichenketten() {
        User user = nutzerMitEmail("max@example.com");

        assertTrue(AdminView.passtZumFilter(user, "ample"));
        assertFalse(AdminView.passtZumFilter(user, "krimi"));
    }

    @Test
    void leererFilterFindetAlleMitEmail() {
        assertTrue(AdminView.passtZumFilter(nutzerMitEmail("max@example.com"), ""));
    }

    @Test
    void nutzerOhneEmailPasstNie() {
        assertFalse(AdminView.passtZumFilter(new User(), ""),
                "Eine fehlende E-Mail darf keine Exception auslösen und nicht treffen");
    }

    @Test
    void filtereListeLiefertDieGefilterteListe() {
        User a = nutzerMitEmail("anna@example.com");
        User b = nutzerMitEmail("bert@example.com");
        User c = nutzerMitEmail("ANNA2@example.com");

        List<User> treffer = AdminView.filtereListe(List.of(a, b, c), "anna");

        assertEquals(List.of(a, c), treffer);
    }

    @Test
    void filtereListeLiefertLeereListeOhneTreffer() {
        assertTrue(AdminView.filtereListe(
                List.of(nutzerMitEmail("anna@example.com")), "krimi").isEmpty());
    }

    @Test
    void filtereListeBehandeltNullAlsLeerenFilter() {
        User a = nutzerMitEmail("anna@example.com");

        assertEquals(List.of(a), AdminView.filtereListe(List.of(a), null));
    }
}
