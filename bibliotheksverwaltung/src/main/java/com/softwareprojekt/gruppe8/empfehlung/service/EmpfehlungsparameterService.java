package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungsparameterDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlungsparameter;
import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsparameterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

/**
 * Verwaltet die Empfehlungsparameter durch das Laden für den Algorithmus und den Admin-Bereich, das Ändern und
 * das Zurücksetzen auf die Standardwerte sowie das Anlegen fehlender Parameter.
 *
 * @author Niklas Prell
 */
@Service
public class EmpfehlungsparameterService {

    private final EmpfehlungsparameterRepository empfehlungsparameterRepository;

    /**
     * Erzeugt den Service.
     *
     * @param empfehlungsparameterRepository Zugriff auf die gespeicherten Parameter
     */
    public EmpfehlungsparameterService(EmpfehlungsparameterRepository empfehlungsparameterRepository) {
        this.empfehlungsparameterRepository = empfehlungsparameterRepository;
    }

    /**
     * Lädt alle Parameter für die Anzeige im Admin-Bereich.
     *
     * @return alle Parameter, sortiert nach ihrer Kennung
     */
    public List<EmpfehlungsparameterDto> getEmpfehlungsparameter() {
        return empfehlungsparameterRepository.findAllByOrderByDefinitionAsc().stream()
                .map(parameter -> new EmpfehlungsparameterDto(parameter.getDefinition(), parameter.getWert()))
                .toList();
    }

    /**
     * Liefert die aktuellen Werte aller Parameter für den Empfehlungsalgorithmus.
     *
     * @return aktuelle Werte, zugeordnet zu ihrer Parameterdefinition
     */
    public Map<EmpfehlungsparameterDefinition, Double> getAktuelleWerte() {
        Map<EmpfehlungsparameterDefinition, Double> parameter = new HashMap<>();
        for (Empfehlungsparameter empfehlungsparameter : empfehlungsparameterRepository.findAll()) {
            parameter.put(empfehlungsparameter.getDefinition(), empfehlungsparameter.getWert());
        }
        return parameter;
    }

    /**
     * Speichert neue Werte für die übergebenen Parameter. Ist ein Wert ungültig, wird keine
     * der Änderungen übernommen.
     *
     * @param parameterWerte neue Werte, zugeordnet zu ihrer Parameterdefinition
     * @throws NoSuchElementException   wenn ein Parameter nicht in der Datenbank steht
     * @throws IllegalArgumentException wenn ein Wert außerhalb der erlaubten Grenzen liegt
     */
    @Transactional
    public void speichern(Map<EmpfehlungsparameterDefinition, Double> parameterWerte) {
        parameterWerte.forEach((definition, wert) -> empfehlungsparameterRepository.findById(definition)
                .orElseThrow(() -> new NoSuchElementException("Parameter " + definition + " fehlt in der Datenbank.")).setWert(wert));
    }

    /**
     * Setzt alle Parameter auf ihre Standardwerte zurück.
     */
    @Transactional
    public void zuruecksetzen() {
        empfehlungsparameterRepository.findAll().forEach(Empfehlungsparameter::aufStandardZuruecksetzen);
    }

    /**
     * Legt alle Parameter mit ihrem Standardwert an, die noch nicht in der Datenbank stehen.
     * Bereits gespeicherte Werte bleiben unverändert.
     */
    @Transactional
    public void fehlendeParameterAnlegen() {
        for (EmpfehlungsparameterDefinition definition : EmpfehlungsparameterDefinition.values()) {
            if (empfehlungsparameterRepository.findById(definition).isEmpty()) {
                empfehlungsparameterRepository.save(new Empfehlungsparameter(definition));
            }
        }
    }
}
