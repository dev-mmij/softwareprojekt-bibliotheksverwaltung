package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Arten von Begründungen, mit denen eine Empfehlung erklärt wird.
 *
 * @author Niklas Prell
 */
public enum Begruendungsart {
    /**
     * Genres und Autoren des Buches sind dem Benutzer noch unbekannt
     */
    ENTDECKUNG,
    /**
     * Der Benutzer hat das Buch bereits mit einem Like bewertet
     */
    BEREITS_GEMOCHT,
    /**
     * Der Benutzer folgt einem Autor des Buches
     */
    GEFOLGTER_AUTOR,
    /**
     * Das Buch gehört zu einem der Lieblingsgenres des Benutzers
     */
    LIEBLINGSGENRE,
    /**
     * Andere Bücher eines der Genres des empfohlenen Buches haben dem Benutzer bereits gefallen
     */
    GEMOCHTES_GENRE,
    /**
     * Andere Bücher eines der Autoren des empfohlenen Buches haben dem Benutzer bereits gefallen
     */
    GEMOCHTER_AUTOR,
    /**
     * Default-Fall, keine der anderen Begründungen trifft zu.
     */
    ALLGEMEIN
}
