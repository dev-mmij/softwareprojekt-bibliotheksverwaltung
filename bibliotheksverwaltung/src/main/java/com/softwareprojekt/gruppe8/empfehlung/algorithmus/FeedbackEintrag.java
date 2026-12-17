package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;

/**
 * Feedback des Benutzers zu einem empfohlenen Buch.
 *
 * @param buchId   ID des bewerteten Buches
 * @param feedback {@code LIKE} oder {@code DISLIKE}
 * @param position neueste Position im Verlauf zum Zeitpunkt der Bewertung
 * @author Niklas Prell
 */
public record FeedbackEintrag(Long buchId, Feedback feedback, int position) {
    /**
     * Prüft, dass nur Feedback-Einträge erstellt werden für Bücher mit einer tatsächlichen Bewertung
     *
     * @throws IllegalArgumentException wenn das Feedback {@code Feedback.NICHT_BEWERTET} ist
     */
    public FeedbackEintrag {
        if (feedback == Feedback.NICHT_BEWERTET) {
            throw new IllegalArgumentException("Ein nicht bewertetes Buch hat keinen Feedback-Eintrag.");
        }
    }
}
