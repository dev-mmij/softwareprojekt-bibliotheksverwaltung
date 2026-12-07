package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import java.util.Map;

/**
 * Enhält die Daten eines Buches, die der Empfehlungsalgorithmus benötigt, unabhängig von der Datenbank-Entity.
 *
 * @param id      ID des Buches
 * @param titel   Titel des Buches
 * @param genres  Genres des Buches mit der Zuordnung ihrer ID zur Bezeichnung
 * @param autoren Autoren des Buches mit der Zuordnung ihrer ID zum Namen
 * @author Niklas Prell
 */
public record BuchInfo(Long id, String titel, Map<Long, String> genres, Map<Long, String> autoren) {
}
