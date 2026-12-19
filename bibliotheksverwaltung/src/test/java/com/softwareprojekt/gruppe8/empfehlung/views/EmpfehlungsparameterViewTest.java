package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungsparameterService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.textfield.NumberField;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testet die Admin-Ansicht der Empfehlungsparameter zusammen mit dem Service und der Datenbank.
 *
 * @author Niklas Prell
 */
@SpringBootTest
@Transactional
class EmpfehlungsparameterViewTest {
    @Autowired
    private EmpfehlungsparameterService empfehlungsparameterService;

    private EmpfehlungsparameterView view;

    @BeforeEach
    void setUp() {
        view = new EmpfehlungsparameterView(empfehlungsparameterService);
    }

    /**
     * Liefert eine Komponente und alle darin enthaltenen Komponenten.
     *
     * @param komponente Komponente, bei der begonnen wird
     * @return alle gefundenen Komponenten
     */
    private List<Component> alleKomponenten(Component komponente) {
        List<Component> gefunden = new ArrayList<>();
        gefunden.add(komponente);
        komponente.getChildren().forEach(kind -> gefunden.addAll(alleKomponenten(kind)));
        return gefunden;
    }

    private List<NumberField> zahlenfelder() {
        List<NumberField> felder = new ArrayList<>();
        for (Component komponente : alleKomponenten(view)) {
            if (komponente instanceof NumberField feld) {
                felder.add(feld);
            }
        }
        return felder;
    }

    @Test
    void zeigtFuerJedenParameterEinZahlenfeld() {
        assertEquals(EmpfehlungsparameterDefinition.values().length, zahlenfelder().size());
    }

    @Test
    void zuGrosserWertWirdAufMaximumGesetzt() {
        NumberField feld = zahlenfelder().getFirst();

        feld.setValue(feld.getMax() + 1);

        assertEquals(feld.getMax(), feld.getValue());
    }

    @Test
    void klickAufSpeichernUebernimmtDieEingestelltenWerte() {
        // Das Minimum ist für jeden Parameter ein gültiger Wert
        zahlenfelder().forEach(feld -> feld.setValue(feld.getMin()));

        for (Component komponente : alleKomponenten(view)) {
            if (komponente instanceof Button button && button.getText().equals("Speichern")) {
                button.click();
            }
        }

        Map<EmpfehlungsparameterDefinition, Double> gespeicherteWerte = empfehlungsparameterService.getAktuelleWerte();
        for (EmpfehlungsparameterDefinition definition : EmpfehlungsparameterDefinition.values()) {
            assertEquals(definition.getMinimum(), gespeicherteWerte.get(definition));
        }
    }
}