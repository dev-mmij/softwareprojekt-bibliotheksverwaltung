package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsparameterRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Testet den {@link EmpfehlungsparameterService} zusammen mit der Datenbank.
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class EmpfehlungsparameterServiceTest {

    @Autowired
    private EmpfehlungsparameterService empfehlungsparameterService;
    @Autowired
    private EmpfehlungsparameterRepository empfehlungsparameterRepository;

    @Test
    void legtBeimStartAlleParameterMitStandardwertAn() {
        // Die Parameter wurden beim Start der Anwendung von EmpfehlungsparameterInitialisierung angelegt
        Map<EmpfehlungsparameterDefinition, Double> werte = empfehlungsparameterService.getAktuelleWerte();

        assertEquals(EmpfehlungsparameterDefinition.values().length, werte.size());
        assertEquals(EmpfehlungsparameterDefinition.ZUFALL_MAX.getStandardwert(), werte.get(EmpfehlungsparameterDefinition.ZUFALL_MAX));
    }

    @Test
    void legtGeloeschtenParameterMitStandardwertNeuAn() {
        // Simuliert einen neuen Parameter, der noch nicht in der Datenbank steht
        empfehlungsparameterRepository.deleteById(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        empfehlungsparameterService.fehlendeParameterAnlegen();

        assertEquals(EmpfehlungsparameterDefinition.ZUFALL_MAX.getStandardwert(),
                empfehlungsparameterService.getAktuelleWerte().get(EmpfehlungsparameterDefinition.ZUFALL_MAX));
    }

    @Test
    void fehlendeParameterAnlegenUeberschreibtVorhandeneWerteNicht() {
        // Ein vom Standardwert abweichender, gültiger Wert
        empfehlungsparameterService.speichern(Map.of(EmpfehlungsparameterDefinition.ZUFALL_MAX, 0.4));
        empfehlungsparameterService.fehlendeParameterAnlegen();

        assertEquals(0.4, empfehlungsparameterService.getAktuelleWerte().get(EmpfehlungsparameterDefinition.ZUFALL_MAX));
    }

    @Test
    void zuruecksetzenStelltStandardwerteWiederHer() {
        empfehlungsparameterService.speichern(Map.of(EmpfehlungsparameterDefinition.ZUFALL_MAX, 0.4));

        empfehlungsparameterService.zuruecksetzen();

        assertEquals(EmpfehlungsparameterDefinition.ZUFALL_MAX.getStandardwert(),
                empfehlungsparameterService.getAktuelleWerte().get(EmpfehlungsparameterDefinition.ZUFALL_MAX));
    }

    @Test
    void speichernLehntUngueltigenWertAb() {
        // ZUFALL_MAX darf höchstens 0.5 sein
        assertThrows(IllegalArgumentException.class,
                () -> empfehlungsparameterService.speichern(Map.of(EmpfehlungsparameterDefinition.ZUFALL_MAX, 0.9)));
    }
}