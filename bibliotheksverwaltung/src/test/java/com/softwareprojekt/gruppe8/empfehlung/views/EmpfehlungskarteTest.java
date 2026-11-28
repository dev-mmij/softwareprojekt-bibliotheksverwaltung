package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.domain.Feedback;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmpfehlungskarteTest {

    @Test
    void liefertKorrektesFeedback(){
        assertEquals(Feedback.LIKE, Empfehlungskarte.naechstesFeedback(Feedback.NICHT_BEWERTET, Feedback.LIKE));
        assertEquals(Feedback.NICHT_BEWERTET, Empfehlungskarte.naechstesFeedback(Feedback.LIKE, Feedback.LIKE));
        assertEquals(Feedback.DISLIKE, Empfehlungskarte.naechstesFeedback(Feedback.LIKE, Feedback.DISLIKE));
        assertEquals(Feedback.LIKE, Empfehlungskarte.naechstesFeedback(Feedback.DISLIKE, Feedback.LIKE));
        assertEquals(Feedback.NICHT_BEWERTET, Empfehlungskarte.naechstesFeedback(Feedback.DISLIKE, Feedback.DISLIKE));
        assertEquals(Feedback.DISLIKE, Empfehlungskarte.naechstesFeedback(Feedback.NICHT_BEWERTET, Feedback.DISLIKE));
    }

}