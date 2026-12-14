package com.softwareprojekt.gruppe8.konto.entity;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die Entitäten rund um Freundschaft, Blockierung, Stummschaltung und
 * Nachrichten: Konstruktoren, Standardwerte und Getter/Setter.
 *
 * @author ...
 */
class FreundschaftenTest {

    // ---------- Freundschaft ----------

    @Test
    void neueFreundschaftHatNurLeereFelder() {
        Freundschaft freundschaft = new Freundschaft();

        assertNull(freundschaft.getNutzer1());
        assertNull(freundschaft.getNutzer2());
        assertNull(freundschaft.getSeit());
    }

    @Test
    void freundschaftSetterSpiegelnDieWerte() {
        Freundschaft freundschaft = new Freundschaft();
        User a = new User();
        User b = new User();
        LocalDateTime seit = LocalDateTime.of(2026, 1, 15, 10, 30);

        freundschaft.setNutzer1(a);
        freundschaft.setNutzer2(b);
        freundschaft.setSeit(seit);

        assertSame(a, freundschaft.getNutzer1());
        assertSame(b, freundschaft.getNutzer2());
        assertEquals(seit, freundschaft.getSeit());
    }

    // ---------- Freundschaftsanfrage ----------

    @Test
    void neueAnfrageIstLeerUndOhneStatus() {
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();

        assertNull(anfrage.getAbsender());
        assertNull(anfrage.getEmpfaenger());
        assertNull(anfrage.getStatus(), "Der Status wird erst beim Bearbeiten gesetzt");
        assertNull(anfrage.getAnfragedatum());
    }

    @Test
    void anfrageSetterSpiegelnDieWerte() {
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        User absender = new User();
        User empfaenger = new User();
        LocalDateTime datum = LocalDateTime.of(2026, 2, 1, 8, 0);

        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.values()[0]);
        anfrage.setAnfragedatum(datum);

        assertSame(absender, anfrage.getAbsender());
        assertSame(empfaenger, anfrage.getEmpfaenger());
        assertEquals(Anfragestatus.values()[0], anfrage.getStatus());
        assertEquals(datum, anfrage.getAnfragedatum());
    }

    // ---------- Blockierung ----------

    @Test
    void blockierungSetztDieZeitpunkteBeimErzeugen() {
        User blockierender = new User();
        User blockierter = new User();

        LocalDateTime vorher = LocalDateTime.now().minusSeconds(1);
        Blockierung blockierung = new Blockierung(blockierender, blockierter);
        LocalDateTime nachher = LocalDateTime.now().plusSeconds(1);

        assertSame(blockierender, blockierung.getBlockierender());
        assertSame(blockierter, blockierung.getBlockierter());
        assertNull(blockierung.getId(), "Die ID vergibt erst die Datenbank");
        assertNotNull(blockierung.getErstelltAm());
        assertTrue(blockierung.getErstelltAm().isAfter(vorher));
        assertTrue(blockierung.getErstelltAm().isBefore(nachher));
    }

    @Test
    void blockierungUebernimmtDieRichtungNichtVertauscht() {
        User blockierender = new User();
        User blockierter = new User();

        Blockierung blockierung = new Blockierung(blockierender, blockierter);

        assertSame(blockierender, blockierung.getBlockierender());
        assertNotSame(blockierter, blockierung.getBlockierender());
    }

    // ---------- Stummschaltung ----------

    @Test
    void stummschaltungUebernimmtNutzerUndFreund() {
        User nutzer = new User();
        User freund = new User();

        Stummschaltung stummschaltung = new Stummschaltung(nutzer, freund);

        assertSame(nutzer, stummschaltung.getNutzer());
        assertSame(freund, stummschaltung.getFreund());
        assertNull(stummschaltung.getId());
    }

    @Test
    void stummschaltungHaeltDieRichtungFest() {
        User nutzer = new User();
        User freund = new User();

        Stummschaltung stummschaltung = new Stummschaltung(nutzer, freund);

        assertNotSame(stummschaltung.getNutzer(), stummschaltung.getFreund(),
                "Die Stummschaltung ist gerichtet und darf nicht symmetrisch werden");
    }

    // ---------- Nachricht ----------

    @Test
    void neueNachrichtIstUngelesenUndTraegtDenZeitpunkt() {
        User absender = new User();
        User empfaenger = new User();

        LocalDateTime vorher = LocalDateTime.now().minusSeconds(1);
        Nachricht nachricht = new Nachricht(absender, empfaenger, "Hallo");
        LocalDateTime nachher = LocalDateTime.now().plusSeconds(1);

        assertFalse(nachricht.isGelesen(), "Eine neue Nachricht ist ungelesen");
        assertSame(absender, nachricht.getAbsender());
        assertSame(empfaenger, nachricht.getEmpfaenger());
        assertEquals("Hallo", nachricht.getInhalt());
        assertNotNull(nachricht.getGesendetAm());
        assertTrue(nachricht.getGesendetAm().isAfter(vorher));
        assertTrue(nachricht.getGesendetAm().isBefore(nachher));
    }

    @Test
    void nachrichtKannAlsGelesenMarkiertWerden() {
        Nachricht nachricht = new Nachricht(new User(), new User(), "Text");

        nachricht.setGelesen(true);

        assertTrue(nachricht.isGelesen());
    }

    @Test
    void nachrichtBehaeltDenInhaltUnveraendert() {
        Nachricht nachricht = new Nachricht(new User(), new User(), "  Leerzeichen bleiben  ");

        assertEquals("  Leerzeichen bleiben  ", nachricht.getInhalt());
    }
}
