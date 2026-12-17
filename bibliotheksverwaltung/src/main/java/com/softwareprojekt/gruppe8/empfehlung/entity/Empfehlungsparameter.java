package com.softwareprojekt.gruppe8.empfehlung.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;

/**
 * Einstellbarer Wert des Empfehlungsalgorithmus, den Admins ändern können, um das Verhalten der
 * Empfehlungsauswahl zu beeinflussen. Grenzen, Standardwert und Beschreibung stammen aus der
 * zugehörigen {@link EmpfehlungsparameterDefinition}, gespeichert wird nur der aktuelle Wert.
 *
 * @author Niklas Prell
 */

@Entity
public class Empfehlungsparameter {

    // Die Definition ist zugleich der Primärschlüssel und wird über ihren Namen als Kennung gespeichert
    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "kennung")
    private EmpfehlungsparameterDefinition definition;

    @Column(nullable = false)
    private double wert;

    // Parameterloser Konstruktor für JPA
    protected Empfehlungsparameter() {
        super();
    }

    /**
     * Erzeugt einen Parameter mit dem Standardwert seiner Definition.
     *
     * @param definition Definition des Parameters
     */
    public Empfehlungsparameter(EmpfehlungsparameterDefinition definition) {
        this.definition = definition;
        setWert(this.definition.getStandardwert());
    }

    public EmpfehlungsparameterDefinition getDefinition() {
        return definition;
    }

    public double getWert() {
        return wert;
    }

    /**
     * Setzt einen neuen Wert, sofern er innerhalb der Grenzen der Definition liegt.
     *
     * @param wert neuer Wert
     * @throws IllegalArgumentException wenn der Wert außerhalb der erlaubten Grenzen liegt
     */
    public void setWert(double wert) {
        definition.pruefe(wert);
        this.wert = wert;
    }

    /**
     * Setzt den Wert auf den Standardwert der Definition zurück.
     */
    public void aufStandardZuruecksetzen() {
        setWert(definition.getStandardwert());
    }
}
