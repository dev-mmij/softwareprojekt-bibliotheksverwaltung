package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Beschreibt, warum ein Buch empfohlen wird, ohne den angezeigten Text festzulegen.
 *
 * @param art   Art der Begründung, z.B. ein gemochtes Genre, ein gemochter Autor oder eine Entdeckung
 * @param bezug Name des Genres oder Autors, auf den sich die Begründung bezieht bzw. ein leeres String, wenn die
 *              Begründungsart keinen Bezug benötigt
 * @author Niklas Prell
 */
public record Begruendung(Begruendungsart art, String bezug) {
}
