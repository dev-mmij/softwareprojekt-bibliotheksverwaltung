package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Testet das Sortier-Auswahlfeld in "Alle Bücher" ohne Oberfläche
class BibliothekViewSortierungTest {

    private Bibliothekseintrag eintrag(String titel, LocalDate hinzugefuegtAm, Lesestatus status) {
        Buch buch = new Buch();
        buch.setTitel(titel);
        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        eintrag.setBuch(buch);
        eintrag.setHinzugefuegtAm(hinzugefuegtAm);
        eintrag.setLesestatus(status);
        return eintrag;
    }

    // sortiert die Liste mit der gewählten Sortierung und gibt die Titel in der neuen Reihenfolge zurück
    private List<String> sortiereTitel(List<Bibliothekseintrag> eintraege, BibliothekView.Sortierung sortierung) {
        return eintraege.stream()
                .sorted(BibliothekView.vergleicher(sortierung))
                .map(e -> e.getBuch().getTitel())
                .toList();
    }

    @Test
    void neueste_neuestesBuchZuerst() {
        Bibliothekseintrag alt = eintrag("Alt", LocalDate.of(2026, 10, 1), null);
        Bibliothekseintrag neu = eintrag("Neu", LocalDate.of(2026, 12, 1), null);

        assertEquals(List.of("Neu", "Alt"), sortiereTitel(List.of(alt, neu), BibliothekView.Sortierung.NEUESTE));
    }

    @Test
    void aelteste_aeltestesBuchZuerst() {
        Bibliothekseintrag alt = eintrag("Alt", LocalDate.of(2026, 10, 1), null);
        Bibliothekseintrag neu = eintrag("Neu", LocalDate.of(2026, 12, 1), null);

        assertEquals(List.of("Alt", "Neu"), sortiereTitel(List.of(neu, alt), BibliothekView.Sortierung.AELTESTE));
    }

    @Test
    void titel_alphabetischOhneRuecksichtAufGrossKleinschreibung() {
        LocalDate heute = LocalDate.now();
        List<Bibliothekseintrag> liste = List.of(
                eintrag("Zorn", heute, null),
                eintrag("faust", heute, null),
                eintrag("Animal Farm", heute, null));

        // "faust" klein geschrieben muss trotzdem zwischen A und Z landen
        assertEquals(List.of("Animal Farm", "faust", "Zorn"),
                sortiereTitel(liste, BibliothekView.Sortierung.TITEL));
    }

    @Test
    void status_reihenfolgeWieImEnum_ohneStatusAmEnde() {
        LocalDate heute = LocalDate.now();
        List<Bibliothekseintrag> liste = List.of(
                eintrag("Ohne", heute, null),
                eintrag("Gelesen", heute, Lesestatus.GELESEN),
                eintrag("Möchte", heute, Lesestatus.MOECHTE_ICH_LESEN));

        assertEquals(List.of("Möchte", "Gelesen", "Ohne"),
                sortiereTitel(liste, BibliothekView.Sortierung.STATUS));
    }
}