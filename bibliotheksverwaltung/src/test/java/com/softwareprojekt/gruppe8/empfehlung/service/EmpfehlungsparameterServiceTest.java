package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.domain.EmpfehlungsparameterDefinition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class EmpfehlungsparameterServiceTest {

    @Autowired
    private EmpfehlungsparameterService empfehlungsparameterService;

    @Test
    void legtBeimStartAlleParameterMitStandardwertAn() {
        Map<EmpfehlungsparameterDefinition, Double> werte = empfehlungsparameterService.getAktuelleWerte();

        assertEquals(EmpfehlungsparameterDefinition.values().length, werte.size());
        assertEquals(EmpfehlungsparameterDefinition.ZUFALL_MAX.getStandardwert(), werte.get(EmpfehlungsparameterDefinition.ZUFALL_MAX));
    }

}