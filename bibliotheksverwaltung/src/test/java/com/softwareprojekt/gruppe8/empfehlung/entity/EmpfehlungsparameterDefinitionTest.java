package com.softwareprojekt.gruppe8.empfehlung.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmpfehlungsparameterDefinitionTest {

    //Toleranz
    private static final double TOLERANZ = 0.0000000001;
    @Test
    void rundetAufDieNaechsteSchrittweite() {
        assertEquals(0.06, EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE.naechsterGueltigerWert(0.0643), TOLERANZ);
        assertEquals(0.07, EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE.naechsterGueltigerWert(0.06501), TOLERANZ);
    }

    @Test
    void begrenztAufMinimumUndMaximum() {
        assertEquals(0.5, EmpfehlungsparameterDefinition.ZUFALL_MAX.naechsterGueltigerWert(0.8), TOLERANZ);
        assertEquals(-1.0, EmpfehlungsparameterDefinition.GEWICHT_MIN.naechsterGueltigerWert(-2.0), TOLERANZ);
    }

    @Test
    void pruefeWirftExceptionBeiUngueltigemWert() {
        assertThrows(IllegalArgumentException.class,
                () -> EmpfehlungsparameterDefinition.ZUFALL_MAX.pruefe(0.6)); //Ueber dem Maximum
    }

    @Test
    void alleStandardwerteSindGueltig() {
        for (EmpfehlungsparameterDefinition definition : EmpfehlungsparameterDefinition.values()) {
            assertTrue(definition.istGueltig(definition.getStandardwert()), definition.name());
        }
    }

}