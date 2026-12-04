package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendung;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendungsart;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegelbasierterFormuliererTest {
    @Test
    void jedeBegruendungsartLiefertEinenText() {
        RegelbasierterFormulierer formulierer = new RegelbasierterFormulierer();
        for (Begruendungsart art: Begruendungsart.values()) {
            String text = formulierer.formuliere(new Begruendung(art, "Platzhalter"));
            System.out.println(text);
            assertFalse(text.isEmpty(), art.name());
        }
    }

    @Test
    void bezugIstTeilDesBegruendungstextes() {
        RegelbasierterFormulierer formulierer = new RegelbasierterFormulierer();
        String text = formulierer.formuliere(new Begruendung(Begruendungsart.LIEBLINGSGENRE, "Fantasy"));
        assertTrue(text.contains("Fantasy"));
    }

}