package com.softwareprojekt.gruppe8.konto.views;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet die reinen Rechenfunktionen der {@link FreundeProfilView}. Die View
 * selbst braucht einen laufenden Kontext und wird hier nicht geprüft.
 *
 * @author ...
 */
class FreundeProfilViewTest {

    @Test
    void wertOderLeerMachtAusNullEinenLeerenString() {
        assertEquals("", FreundeProfilView.wertOderLeer(null));
    }

    @Test
    void wertOderLeerTrimmtDenWert() {
        assertEquals("Berlin", FreundeProfilView.wertOderLeer("  Berlin  "));
    }

    @Test
    void kuerzelNimmtJeDenErstenBuchstaben() {
        assertEquals("MM", FreundeProfilView.erstelleKuerzel("Max", "Mustermann"));
    }

    @Test
    void kuerzelLaesstFehlendeTeileWeg() {
        assertEquals("M", FreundeProfilView.erstelleKuerzel("Max", ""));
        assertEquals("M", FreundeProfilView.erstelleKuerzel("", "Mustermann"));
        assertEquals("", FreundeProfilView.erstelleKuerzel("", ""));
    }

    @Test
    void kuerzelIstImmerGrossUndHoechstensZweiZeichen() {
        String kuerzel = FreundeProfilView.erstelleKuerzel("anna", "berta");

        assertEquals("AB", kuerzel);
        assertEquals(2, kuerzel.length());
    }

    @Test
    void kuerzelSvgEnthaeltDasKuerzelUndIstEinDatenbild() {
        String svg = FreundeProfilView.erstelleKuerzelSvg("MM");

        assertTrue(svg.startsWith("data:image/svg+xml;base64,"));
        assertTrue(svg.length() > "data:image/svg+xml;base64,".length());
    }

    @Test
    void anzeigenameFaelltAufNutzerZurueck() {
        assertEquals("Nutzer", FreundeProfilView.anzeigenameOderNutzer(null));
        assertEquals("Nutzer", FreundeProfilView.anzeigenameOderNutzer("   "));
        assertEquals("Maxi", FreundeProfilView.anzeigenameOderNutzer("Maxi"));
    }
}
