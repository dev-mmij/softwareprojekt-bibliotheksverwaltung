package com.softwareprojekt.gruppe8.common.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testet die Seitengrenzen, Schaltflächen und Seitenwechsel der gemeinsamen Navigation.
 *
 * @author Daniil Ovetckii
 */
class ReadlySeitennavigationTest {

    // Findet eine Navigationsschaltfläche anhand ihrer zugänglichen Beschriftung.
    private Button schaltflaeche(ReadlySeitennavigation navigation, String beschreibung) {
        return navigation.getChildren()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(button -> beschreibung.equals(button.getElement().getAttribute("aria-label")))
                .findFirst().orElseThrow();
    }

    @Test
    void seitenindexWirdAufErsteUndLetzteSeiteBegrenzt() {
        assertEquals(0, ReadlySeitennavigation.begrenzeSeite(-5, 10));
        assertEquals(0, ReadlySeitennavigation.begrenzeSeite(0, 10));
        assertEquals(4, ReadlySeitennavigation.begrenzeSeite(4, 10));
        assertEquals(9, ReadlySeitennavigation.begrenzeSeite(20, 10));
        assertEquals(9, ReadlySeitennavigation.begrenzeSeite(Long.MAX_VALUE, 10));
        assertEquals(0, ReadlySeitennavigation.begrenzeSeite(5, 0));
    }

    @Test
    void navigationOhneSeitenIstUnsichtbarUndHinweisKannAngezeigtWerden() {
        ReadlySeitennavigation navigation = ReadlySeitennavigation.erstelle(0, 0, seite -> fail("Kein Seitenwechsel"));
        assertFalse(navigation.isVisible());

        // Der Newsfeed kann bei leerer Liste oder Ladefehler trotzdem einen Hinweis anzeigen.
        navigation.zeigeHinweis("Keine Einträge");
        assertTrue(navigation.isVisible());
        assertFalse(schaltflaeche(navigation, "Vorherige Seite").isEnabled());
        assertFalse(schaltflaeche(navigation, "Nächste Seite").isEnabled());

        List<Span> anzeigen = navigation.getChildren()
                .filter(HorizontalLayout.class::isInstance)
                .flatMap(komponente -> komponente.getChildren())
                .filter(Span.class::isInstance)
                .map(Span.class::cast)
                .toList();
        Span hinweis = anzeigen.stream()
                .filter(span -> "Keine Einträge".equals(span.getText()))
                .findFirst().orElseThrow();
        assertTrue(hinweis.isVisible());
        assertEquals(1L, anzeigen.stream().filter(Span::isVisible).count());

        navigation.zeigeHinweis("Laden fehlgeschlagen");
        assertEquals("Laden fehlgeschlagen", hinweis.getText());
        assertTrue(hinweis.isVisible());

        // Nach einem erfolgreichen Neuladen erscheint wieder die ursprüngliche Seitenanzeige.
        navigation.aktualisiere(0, 3);
        assertTrue(navigation.isVisible());
        assertFalse(hinweis.isVisible());
        assertEquals(2L, anzeigen.stream().filter(Span::isVisible).count());
        assertTrue(anzeigen.stream().anyMatch(span -> span.isVisible() && "1".equals(span.getText())));
        assertTrue(anzeigen.stream().anyMatch(span -> span.isVisible() && "/ 3".equals(span.getText())));
        assertTrue(schaltflaeche(navigation, "Nächste Seite").isEnabled());
    }

    @Test
    void ersteSeiteErlaubtNurVorwaertsNavigation() {
        ReadlySeitennavigation navigation = ReadlySeitennavigation.erstelle(0, 10, seite -> {});

        assertFalse(schaltflaeche(navigation, "Erste Seite").isEnabled());
        assertFalse(schaltflaeche(navigation, "Fünf Seiten zurück").isEnabled());
        assertFalse(schaltflaeche(navigation, "Vorherige Seite").isEnabled());
        assertTrue(schaltflaeche(navigation, "Nächste Seite").isEnabled());
        assertTrue(schaltflaeche(navigation, "Letzte Seite").isEnabled());
    }

    @Test
    void letzteSeiteErlaubtNurRueckwaertsNavigation() {
        ReadlySeitennavigation navigation = ReadlySeitennavigation.erstelle(9, 10, seite -> {});

        assertTrue(schaltflaeche(navigation, "Vorherige Seite").isEnabled());
        assertTrue(schaltflaeche(navigation, "Erste Seite").isEnabled());
        assertFalse(schaltflaeche(navigation, "Nächste Seite").isEnabled());
        assertFalse(schaltflaeche(navigation, "Fünf Seiten weiter").isEnabled());
        assertFalse(schaltflaeche(navigation, "Letzte Seite").isEnabled());
    }

    @Test
    void beiWenigenSeitenWerdenGrosseSpruengeAusgeblendet() {
        ReadlySeitennavigation navigation = ReadlySeitennavigation.erstelle(1, 5, seite -> {});

        assertFalse(schaltflaeche(navigation, "Erste Seite").isVisible());
        assertFalse(schaltflaeche(navigation, "Fünf Seiten zurück").isVisible());
        assertFalse(schaltflaeche(navigation, "Fünf Seiten weiter").isVisible());
        assertFalse(schaltflaeche(navigation, "Letzte Seite").isVisible());
        assertTrue(schaltflaeche(navigation, "Vorherige Seite").isVisible());
        assertTrue(schaltflaeche(navigation, "Nächste Seite").isVisible());

        navigation.aktualisiere(1, 6);
        assertTrue(schaltflaeche(navigation, "Fünf Seiten weiter").isVisible());
    }

    @Test
    void schaltflaechenLiefernGueltigeNullbasierteZielseiten() {
        List<Integer> zielseiten = new ArrayList<>();
        ReadlySeitennavigation navigation = ReadlySeitennavigation.erstelle(6, 10, zielseiten::add);

        // Der Aufrufer lädt die Zielseite und aktualisiert die Navigation separat.
        schaltflaeche(navigation, "Erste Seite").click();
        schaltflaeche(navigation, "Fünf Seiten zurück").click();
        schaltflaeche(navigation, "Vorherige Seite").click();
        schaltflaeche(navigation, "Nächste Seite").click();
        schaltflaeche(navigation, "Fünf Seiten weiter").click();
        schaltflaeche(navigation, "Letzte Seite").click();

        assertEquals(List.of(0, 1, 5, 7, 9, 9), zielseiten);
    }
}
