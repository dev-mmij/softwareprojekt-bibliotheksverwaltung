package com.softwareprojekt.gruppe8.bibliothek.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

// Testet die wenigen Regeln, die direkt in den Entities stecken
class BibliothekEntitiesTest {

    // jeder Status hat den richtigen Anzeigenamen für die Oberfläche
    @ParameterizedTest
    @CsvSource({
            "MOECHTE_ICH_LESEN, Möchte ich lesen",
            "LESE_ICH_GERADE, Lese ich gerade",
            "GELESEN, Gelesen",
            "ABGEBROCHEN, Abgebrochen"
    })
    void lesestatus_hatRichtigenAnzeigenamen(Lesestatus status, String erwarteterName) {
        assertEquals(erwarteterName, status.getAnzeigename());
    }

    @Test
    void neuesRegal_hatLeereBuecherliste() {
        Regal regal = new Regal();

        // darf nicht null sein, sonst stürzt getEintraege().add(...) ab
        assertNotNull(regal.getEintraege());
        assertTrue(regal.getEintraege().isEmpty());
    }

    @Test
    void neuerBibliothekseintrag_hatKeinenStatusUndKeinePosition() {
        Bibliothekseintrag eintrag = new Bibliothekseintrag();

        assertNull(eintrag.getLesestatus());
        assertNull(eintrag.getReadlistPosition());
    }
}