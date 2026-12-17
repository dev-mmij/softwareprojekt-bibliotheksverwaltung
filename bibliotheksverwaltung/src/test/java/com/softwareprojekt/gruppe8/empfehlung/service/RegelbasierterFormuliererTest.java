package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendung;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendungsart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet, dass für jede Begründungsart ein Text formuliert wird und der Bezug darin vorkommt.
 *
 * @author Niklas Prell
 */
class RegelbasierterFormuliererTest {
    @Test
    void jedeBegruendungsartLiefertEinenText() {
        RegelbasierterFormulierer formulierer = new RegelbasierterFormulierer();
        for (Begruendungsart art : Begruendungsart.values()) {
            String text = formulierer.formuliere(new Begruendung(art, "Platzhalter"));
            assertFalse(text.isBlank(), art.name()); // Auch Texte nur aus Leerzeichen
        }
    }

    @Test
    void bezugIstTeilDesBegruendungstextes() {
        RegelbasierterFormulierer formulierer = new RegelbasierterFormulierer();
        String text = formulierer.formuliere(new Begruendung(Begruendungsart.LIEBLINGSGENRE, "Fantasy"));
        assertTrue(text.contains("Fantasy"));
    }
}