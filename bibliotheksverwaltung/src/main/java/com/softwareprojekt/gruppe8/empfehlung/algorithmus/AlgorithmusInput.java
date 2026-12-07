package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import java.util.List;
import java.util.Set;

/**
 * Enthält alle Daten, die der Algorithmus zur Berechnung einer neuen Runde von Buchempfehlungen benötigt.
 *
 * @param alleBuecher            alle Bücher, die grundsätzlich empfohlen werden können
 * @param verlauf                bisherige Empfehlungen des Benutzers mit Feedback und Positionen
 * @param lieblingsgenreIds      IDs der vom Benutzer gewählten Lieblingsgenres
 * @param gefolgteAutorIds       IDs der Autoren, denen der Benutzer folgt
 * @param ausgeschlosseneBuchIds IDs der Bücher, die nicht empfohlen werden sollen, da sie bereits in der Bibliothek oder
 *                               auf der Wunschliste des Benutzers stehen
 * @param naechstePosition       Position, die der erste Vorschlag einer neuen Empfehlungsrunde erhält
 * @author Niklas Prell
 */

public record AlgorithmusInput(List<BuchInfo> alleBuecher, Verlauf verlauf, Set<Long> lieblingsgenreIds,
                               Set<Long> gefolgteAutorIds, Set<Long> ausgeschlosseneBuchIds, int naechstePosition) {
}
