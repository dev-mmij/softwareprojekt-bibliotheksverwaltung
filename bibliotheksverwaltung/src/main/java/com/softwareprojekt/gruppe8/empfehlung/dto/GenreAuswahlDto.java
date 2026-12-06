package com.softwareprojekt.gruppe8.empfehlung.dto;

/**
 * Ein Genre, das bei der Auswahl der Lieblingsgenres angezeigt wird.
 *
 * @param id          ID des Genres
 * @param bezeichnung angezeigter Name des Genres
 * @author Niklas Prell
 */
public record GenreAuswahlDto(Long id, String bezeichnung) {
}
