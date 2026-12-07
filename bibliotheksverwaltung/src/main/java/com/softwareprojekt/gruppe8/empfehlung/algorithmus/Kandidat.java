package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Ein Buch, das für die aktuelle Empfehlungsrunde infrage kommt, zusammen mit seiner Klasse und seinem Score.
 *
 * @param buch            das Buch
 * @param klasse          Kandidatenklasse des Buches, abhängig vom bisherigen Verlauf
 * @param empfehlungScore berechneter Wert, wie gut das Buch zum Benutzer passt. Je höher der Wert, desto besser
 * @author Niklas Prell
 */
public record Kandidat(BuchInfo buch, Kandidatenklasse klasse, double empfehlungScore) {

}
