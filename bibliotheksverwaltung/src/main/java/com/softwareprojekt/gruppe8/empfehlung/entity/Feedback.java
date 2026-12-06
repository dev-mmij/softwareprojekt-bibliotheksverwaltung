package com.softwareprojekt.gruppe8.empfehlung.entity;

/**
 * Mögliche Rückmeldungen eines Benutzers zu einer Empfehlung.
 *
 * @author Niklas Prell
 */
public enum Feedback {
    /**
     * Der Benutzer hat das Buch mit Daumen hoch bewertet.
     */
    LIKE,
    /**
     * Der Benutzer hat das Buch mit Daumen runter bewertet.
     */
    DISLIKE,
    /**
     * Der Benutzer hat die Empfehlung nicht bewertet oder seine Bewertung zurückgenommen.
     */
    NICHT_BEWERTET
}
