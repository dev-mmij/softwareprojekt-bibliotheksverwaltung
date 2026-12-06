package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

/**
 * Einordnung eines Kandidaten anhand seines bisherigen Verlaufs. Die Klasse bestimmt, ob zum Empfehlungsscore ein
 * Bonus addiert oder einen Abzug subtrahiert wird.
 *
 * @author Niklas Prell
 */
public enum Kandidatenklasse {
    /**
     * Das Buch wurde dem Benutzer noch nie empfohlen. Es erhält den Bonus {@code EmpfehlungsparameterDefinition.BONUS_NEU}.
     */
    NEU,
    /**
     * Das Buch wurde bereits empfohlen, aber nicht bewertet. Es erhält den Abzug {@code EmpfehlungsparameterDefinition.ABZUG_UEBERSPRUNGENE}.
     */
    UEBERSPRUNGEN,
    /**
     * Das Buch wurde bereits empfohlen und mit einem Like bewertet. Es erhält den Abzug {@code EmpfehlungsparameterDefinition.ABZUG_GELIKED}.
     */
    GELIKED
}
