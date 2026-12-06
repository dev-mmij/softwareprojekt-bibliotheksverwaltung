package com.softwareprojekt.gruppe8.empfehlung.dto;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;

/**
 * Enthält einen Empfehlungsparameter mit seinem aktuellen Wert für die Anzeige im Admin-Bereich.
 *
 * @param definition Definition des Parameters
 * @param wert       aktuell gespeicherter Wert
 */
public record EmpfehlungsparameterDto(EmpfehlungsparameterDefinition definition, double wert) {
}
