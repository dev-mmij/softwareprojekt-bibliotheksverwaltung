package com.softwareprojekt.gruppe8.konto.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet {@link Rolle} und {@link Profil}: Konstruktoren, Getter/Setter und den
 * zusammengesetzten Namen.
 *
 * @author ...
 */
class RolleundProfiltest {
    @Test
    void rolleUebernimmtWerteAusDemKonstruktor() {
        Rolle rolle = new Rolle(RoleType.USER, "Beschreibung");

        assertEquals(RoleType.USER, rolle.getName());
        assertEquals("Beschreibung", rolle.getBeschreibung());
        assertNull(rolle.getRollenId(), "Die ID vergibt erst die Datenbank");
        assertTrue(rolle.getUser().isEmpty());
    }

    @Test
    void rolleSetterAendernDieWerte() {
        Rolle rolle = new Rolle(RoleType.USER, "alt");

        rolle.setName(RoleType.ADMIN);
        rolle.setBeschreibung("neu");

        assertEquals(RoleType.ADMIN, rolle.getName());
        assertEquals("neu", rolle.getBeschreibung());
    }

    @Test
    void profilUebernimmtWerteAusDemKonstruktor() {
        byte[] bild = {1, 2, 3};

        Profil profil = new Profil(bild, "maxi", "Max", "Mustermann", "Bio", "Berlin");

        assertSame(bild, profil.getProfilbild());
        assertEquals("maxi", profil.getAnzeigename());
        assertEquals("Max", profil.getVorname());
        assertEquals("Mustermann", profil.getNachname());
        assertEquals("Bio", profil.getKurzeBio());
        assertEquals("Berlin", profil.getStandort());
        assertNull(profil.getProfilId());
    }

    @Test
    void profilSetterAendernDieWerte() {
        Profil profil = new Profil(null, null, null, null, null, null);

        profil.setAnzeigename("neu");
        profil.setVorname("Erika");
        profil.setNachname("Muster");
        profil.setKurzeBio("Neue Bio");
        profil.setStandort("Hamburg");
        profil.setProfilbild(new byte[]{9});

        assertEquals("neu", profil.getAnzeigename());
        assertEquals("Erika Muster", profil.getVollstaendigerName());
        assertEquals("Neue Bio", profil.getKurzeBio());
        assertEquals("Hamburg", profil.getStandort());
        assertEquals(1, profil.getProfilbild().length);
    }
}
