package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet, dass der Verlauf pro Buch nur die neueste Empfehlung berücksichtigt, das Feedback pro Buch
 * liefert und die Abfragen zu Mindestabstand und Bewertungsposition beantwortet.
 *
 * @author Niklas Prell
 */
class VerlaufTest {
    private static final Long HOBBIT_ID = 100L;

    @Test
    void neuesteEmpfehlungWirdBetrachtet() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 1),
                new VerlaufEintrag(HOBBIT_ID, 5)), List.of());
        // Pro Buch zählt nur die Empfehlung mit der höchsten Position
        assertTrue(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertEquals(5, verlauf.letztePosition(HOBBIT_ID));
    }

    @Test
    void neuesteEmpfehlungReihenfolgeInDerListeEgal() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 5),
                new VerlaufEintrag(HOBBIT_ID, 1)), List.of());
        // Auch wenn die ältere Empfehlung zuletzt kommt, bleibt die neueste erhalten
        assertEquals(5, verlauf.letztePosition(HOBBIT_ID));
    }

    @Test
    void liefertFalseBeiJedemFeedbackWennBuchNichtImVerlauf() {
        Verlauf verlauf = new Verlauf(List.of(), List.of());
        assertFalse(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.DISLIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
    }

    @Test
    void wurdeKuerzlichEmpfohlenWirdErkannt() {
        Verlauf verlauf = new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 5)), List.of());
        assertTrue(verlauf.wurdeEmpfohlen(HOBBIT_ID));
        assertTrue(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 24, 20));
        assertFalse(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 25, 20));
        assertFalse(verlauf.wurdeKuerzlichEmpfohlen(HOBBIT_ID, 26, 20));
    }

    @Test
    void feedbackWirdErkannt() {
        Verlauf verlauf = new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 5)),
                List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.DISLIKE, 5)));
        assertTrue(verlauf.hatFeedback(HOBBIT_ID, Feedback.DISLIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.LIKE));
        assertFalse(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
        assertEquals(Feedback.DISLIKE, verlauf.aktuellesFeedback(HOBBIT_ID));
    }

    @Test
    void empfohlenesBuchOhneFeedbackIstNichtBewertet() {
        Verlauf verlauf = new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 5)), List.of());
        assertTrue(verlauf.hatFeedback(HOBBIT_ID, Feedback.NICHT_BEWERTET));
        assertEquals(Feedback.NICHT_BEWERTET, verlauf.aktuellesFeedback(HOBBIT_ID));
    }

    @Test
    void aktuellesFeedbackOhneEintragIstNichtBewertet() {
        Verlauf verlauf = new Verlauf(List.of(), List.of());
        assertEquals(Feedback.NICHT_BEWERTET, verlauf.aktuellesFeedback(HOBBIT_ID));
    }

    @Test
    void bewertungsPositionBleibtBeiErneuterEmpfehlung() {
        Verlauf verlauf = new Verlauf(List.of(
                new VerlaufEintrag(HOBBIT_ID, 5),
                new VerlaufEintrag(HOBBIT_ID, 40)),
                List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.LIKE, 5)));
        // Das Buch wurde erneut angezeigt, das Like stammt aber weiterhin von Position 5
        assertEquals(40, verlauf.letztePosition(HOBBIT_ID));
        assertEquals(5, verlauf.bewertungsPosition(HOBBIT_ID));
    }

    @Test
    void bewertungsPositionOhneFeedbackWirftFehler() {
        Verlauf verlauf = new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 5)), List.of());
        assertThrows(IllegalArgumentException.class, () -> verlauf.bewertungsPosition(HOBBIT_ID));
    }

    @Test
    void feedbackEintragOhneBewertungIstUngueltig() {
        assertThrows(IllegalArgumentException.class, () -> new FeedbackEintrag(HOBBIT_ID, Feedback.NICHT_BEWERTET, 5));
    }
}
