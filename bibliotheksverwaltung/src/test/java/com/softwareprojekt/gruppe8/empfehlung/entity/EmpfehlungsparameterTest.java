package com.softwareprojekt.gruppe8.empfehlung.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmpfehlungsparameterTest {

    private static final double TOLERANZ = 0.0000000001;

    @Test
    void setztStandardWertBeimErzeugen() {
        Empfehlungsparameter parameter = new Empfehlungsparameter(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        assertEquals(parameter.getDefinition().getStandardwert(), parameter.getWert(), TOLERANZ);
    }

    @Test
    void setWertWirftExceptionBeiUngueltigemWert() {
        Empfehlungsparameter parameter = new Empfehlungsparameter(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        assertThrows(IllegalArgumentException.class, () -> parameter.setWert(0.6));
    }
}