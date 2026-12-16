package com.softwareprojekt.gruppe8.empfehlung.dto;

import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;

import java.util.List;


/**
 * Enthält alle Daten, die auf einer Empfehlungskarte angezeigt werden.
 *
 * @param empfehlungId     ID der Empfehlung
 * @param buchId           ID des empfohlenen Buches
 * @param buchTitel        Titel des Buches
 * @param isbn             ISBN des Buches ({@code null}, wenn keine hinterlegt ist)
 * @param autoren          Namen der Autoren
 * @param buchGenres       Bezeichnungen der Genres
 * @param buchCoverUrl     URL des Buchcovers
 * @param empfehlungsgrund Begründung, warum das Buch empfohlen wird
 * @param feedback         bisheriges Feedback des Benutzers zu dieser Empfehlung
 * @param istExploration   {@code true}, wenn es sich um eine Entdeckungsempfehlung handelt
 * @author Niklas Prell
 */

public record EmpfehlungDto(Long empfehlungId, Long buchId, String buchTitel, String isbn, List<String> autoren,
                            List<String> buchGenres, String buchCoverUrl, String empfehlungsgrund, Feedback feedback,
                            boolean istExploration) {
    public EmpfehlungDto {
        autoren = List.copyOf(autoren);
        buchGenres = List.copyOf(buchGenres);
    }
}
