package com.softwareprojekt.gruppe8.empfehlung.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet das Runden und Begrenzen von Parameterwerten sowie die Gültigkeit aller Standardwerte.
 *
 * @author Niklas Prell
 */
class EmpfehlungsparameterDefinitionTest {
    // Erlaubte Abweichung beim Vergleich von double-Werten (Rundungsdifferenzen)
    private static final double TOLERANZ = 0.0000000001;

    @Test
    void rundetAufDieNaechsteSchrittweite() {
        EmpfehlungsparameterDefinition definition = EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE;
        double schritt = definition.getSchrittweite();
        assertEquals(6 * schritt, definition.naechsterGueltigerWert(6.43 * schritt), TOLERANZ);
        assertEquals(7 * schritt, definition.naechsterGueltigerWert(6.501 * schritt), TOLERANZ);
    }

    @Test
    void begrenztAufMinimumUndMaximum() {
        EmpfehlungsparameterDefinition definition = EmpfehlungsparameterDefinition.ZUFALL_MAX;
        assertEquals(definition.getMaximum(), definition.naechsterGueltigerWert(definition.getMaximum() + 1), TOLERANZ);
        assertEquals(definition.getMinimum(), definition.naechsterGueltigerWert(definition.getMinimum() - 1), TOLERANZ);
    }

    @Test
    void pruefeWirftExceptionBeiUngueltigemWert() {
        EmpfehlungsparameterDefinition definition = EmpfehlungsparameterDefinition.ZUFALL_MAX;
        assertThrows(IllegalArgumentException.class,
                () -> definition.pruefe(definition.getMaximum() + definition.getSchrittweite()));
    }

    @Test
    void alleStandardwerteSindGueltig() {
        for (EmpfehlungsparameterDefinition definition : EmpfehlungsparameterDefinition.values()) {
            assertTrue(definition.istGueltig(definition.getStandardwert()), definition.name());
        }
    }
}