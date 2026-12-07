package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Ein vom Algorithmus berechneter Empfehlungsvorschlag für ein Buch.
 *
 * @param buchId         ID des empfohlenen Buches
 * @param position       Position des Vorschlags im Verlauf des Benutzers
 * @param score          berechneter Score, mit dem das Buch ausgewählt wurde
 * @param begruendung    Begründung, warum das Buch empfohlen wird
 * @param istExploration {@code true}, wenn der Vorschlag auf einem Entdeckungsplatz steht
 * @author Niklas Prell
 */
public record Vorschlag(Long buchId, int position, double score, Begruendung begruendung, boolean istExploration) {
}
