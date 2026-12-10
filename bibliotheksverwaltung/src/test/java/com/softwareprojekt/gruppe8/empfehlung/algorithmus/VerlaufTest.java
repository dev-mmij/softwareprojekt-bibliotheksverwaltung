package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet, dass der Verlauf pro Buch nur die neueste Empfehlung berücksichtigt, und prüft die
 * Abfragen zu Feedback und Mindestabstand.
 *
 * @author Niklas Prell
 */
class VerlaufTest {
    private static final Long HOBBIT_ID = 100L;

    @Test
    void neuesteEmpfehlungWirdBetrachtet() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 1, Feedback.LIKE),
                new VerlaufEintrag(HOBBIT_ID, 5, Feedback.DISLIKE)
        ));
        assertTrue(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertTrue(verlauf.hatFeedback(HOBBIT_ID, Feedback.DISLIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
    }

    @Test
    void neuesteEmpfehlungReihenfolgeInDerListeEgal() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 5, Feedback.DISLIKE),
                new VerlaufEintrag(HOBBIT_ID, 1, Feedback.LIKE)
        ));
        assertTrue(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertTrue(verlauf.hatFeedback(HOBBIT_ID, Feedback.DISLIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
    }

    @Test
    void liefertFalseBeiJedemFeedbackWennBuchNichtImVerlauf() {
        Verlauf verlauf = new Verlauf(List.of());
        assertFalse(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.DISLIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
    }

    @Test
    void wurdeKuerzlichEmpfohlenWirdErkannt() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 5, Feedback.DISLIKE)
        ));
        assertTrue(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertTrue(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 24, 20));
        assertFalse(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 25, 20));
        assertFalse(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 26, 20));
    }

    @Test
    void zurueckgenommeneBewertungGilt() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 5, Feedback.LIKE),
                new VerlaufEintrag(HOBBIT_ID, 30, Feedback.NICHT_BEWERTET)
        ));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertTrue(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
        assertEquals(Feedback.NICHT_BEWERTET, verlauf.aktuellesFeedback(HOBBIT_ID));
    }

    @Test
    void aktuellesFeedbackLiefertNeuestenEintrag() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 80, Feedback.DISLIKE),
                new VerlaufEintrag(HOBBIT_ID, 30, Feedback.NICHT_BEWERTET),
                new VerlaufEintrag(HOBBIT_ID, 5, Feedback.LIKE)
        ));
        assertEquals(Feedback.DISLIKE, verlauf.aktuellesFeedback(HOBBIT_ID));
    }

    @Test
    void aktuellesFeedbackOhneEintragIstNichtBewertet() {
        Verlauf verlauf = new Verlauf(List.of());
        assertEquals(Feedback.NICHT_BEWERTET, verlauf.aktuellesFeedback(HOBBIT_ID));
    }
}
