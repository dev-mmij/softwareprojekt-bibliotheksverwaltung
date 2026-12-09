package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testet, wie sich das Feedback einer Empfehlungskarte nach einem Klick auf einen Daumen ändert.
 *
 * @author Niklas Prell
 */
class EmpfehlungskarteTest {

    @Test
    void liefertKorrektesFeedback() {
        // Klick auf einen Daumen setzt das Feedback
        assertEquals(Feedback.LIKE, Empfehlungskarte.naechstesFeedback(Feedback.NICHT_BEWERTET, Feedback.LIKE));
        assertEquals(Feedback.NICHT_BEWERTET, Empfehlungskarte.naechstesFeedback(Feedback.LIKE, Feedback.LIKE));

        // Klick auf den anderen Daumen wechselt das Feedback
        assertEquals(Feedback.DISLIKE, Empfehlungskarte.naechstesFeedback(Feedback.LIKE, Feedback.DISLIKE));
        assertEquals(Feedback.LIKE, Empfehlungskarte.naechstesFeedback(Feedback.DISLIKE, Feedback.LIKE));

        // Erneuter Klick auf denselben Daumen nimmt die Bewertung zurück
        assertEquals(Feedback.NICHT_BEWERTET, Empfehlungskarte.naechstesFeedback(Feedback.DISLIKE, Feedback.DISLIKE));
        assertEquals(Feedback.DISLIKE, Empfehlungskarte.naechstesFeedback(Feedback.NICHT_BEWERTET, Feedback.DISLIKE));
    }
}