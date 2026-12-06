package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Begruendung;

/**
 * Wandelt eine Begründung in einen Text um, der dem Benutzer auf der Empfehlungskarte angezeigt wird.
 * Als Interface umgesetzt, damit die Art der Formulierung austauschbar ist.
 *
 * @author Niklas Prell
 */
public interface BegruendungsFormulierer {
    /**
     * Formuliert den Anzeigetext zu einer Begründung.
     *
     * @param begruendung Art und Bezug der Begründung
     * @return lesbarer Begründungstext
     */
    String formuliere(Begruendung begruendung);
}
