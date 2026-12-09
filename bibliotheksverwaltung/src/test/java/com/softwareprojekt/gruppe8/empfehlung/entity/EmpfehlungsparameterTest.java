package com.softwareprojekt.gruppe8.empfehlung.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testet, dass ein Parameter mit seinem Standardwert angelegt wird und nur gültige Werte annimmt.
 *
 * @author Niklas Prell
 */
class EmpfehlungsparameterTest {
    // Erlaubte Abweichung beim Vergleich von double-Werten (Rundungsdifferenzen)
    private static final double TOLERANZ = 0.0000000001;

    @Test
    void setztStandardWertBeimErzeugen() {
        Empfehlungsparameter parameter = new Empfehlungsparameter(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        assertEquals(parameter.getDefinition().getStandardwert(), parameter.getWert(), TOLERANZ);
    }

    @Test
    void setWertWirftExceptionBeiUngueltigemWert() {
        Empfehlungsparameter parameter = new Empfehlungsparameter(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        double ungueltigerWert = parameter.getDefinition().getMaximum() + parameter.getDefinition().getSchrittweite();
        assertThrows(IllegalArgumentException.class, () -> parameter.setWert(ungueltigerWert));
    }
}