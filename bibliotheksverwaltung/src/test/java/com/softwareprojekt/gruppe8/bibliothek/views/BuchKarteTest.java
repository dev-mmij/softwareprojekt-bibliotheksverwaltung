package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.vaadin.flow.component.button.Button;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// Testet die Buchkarte ohne Browser: geprüft wird, welcher Text in der Karte steht
class BuchKarteTest {

    private Buch erstelleBuch() {
        Buch buch = new Buch();
        buch.setTitel("Faust");
        return buch;
    }

    // gesamter sichtbarer Text der Karte und aller Unterelemente
    private String textVon(BuchKarte karte) {
        return karte.getElement().getTextRecursively();
    }

    @Test
    void karte_zeigtTitelDesBuches() {
        BuchKarte karte = new BuchKarte(erstelleBuch());

        assertTrue(textVon(karte).contains("Faust"));
    }

    @Test
    void zeigeStatus_ohneStatus_zeigtOhneStatus() {
        BuchKarte karte = new BuchKarte(erstelleBuch());

        karte.zeigeStatus(null);

        assertTrue(textVon(karte).contains("Ohne Status"));
    }

    @Test
    void zeigeStatus_gelesen_zeigtAnzeigename() {
        BuchKarte karte = new BuchKarte(erstelleBuch());

        karte.zeigeStatus(Lesestatus.GELESEN);

        assertTrue(textVon(karte).contains("Gelesen"));
    }

    @Test
    void zeigePosition_zeigtPlatznummer() {
        BuchKarte karte = new BuchKarte(erstelleBuch());

        karte.zeigePosition(3);

        assertTrue(textVon(karte).contains("3"));
    }

    @Test
    void setInfoUndAddAktion_erscheinenAufDerKarte() {
        BuchKarte karte = new BuchKarte(erstelleBuch());

        karte.setInfo("Hinzugefügt am 12.11.2026");
        karte.addAktion(new Button("Entfernen"));

        assertTrue(textVon(karte).contains("Hinzugefügt am 12.11.2026"));
        assertTrue(textVon(karte).contains("Entfernen"));
    }

    @Test
    void coverAdresse_ohneIsbn_liefertPlatzhalter() {
        // Buch ohne ISBN hat kein Cover, also muss das Platzhalterbild kommen
        assertEquals(BuchKarte.PLATZHALTER_COVER, BuchKarte.coverAdresse(erstelleBuch()));
    }

    @Test
    void coverAdresse_mitIsbn_liefertCoverVonOpenLibrary() {
        Buch buch = erstelleBuch();
        buch.setIsbn("978-3-15-000001-1");

        assertTrue(BuchKarte.coverAdresse(buch).contains("covers.openlibrary.org"));
    }
}