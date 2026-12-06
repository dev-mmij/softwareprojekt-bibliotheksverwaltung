package com.softwareprojekt.gruppe8.empfehlung.entity;

import jakarta.persistence.*;

/**
 * Einstellbarer Wert des Empfehlungsalgorithmus, der von Admins geaendert werden kann, um das Verhalten
 * der Empfehlungsauswahl zu beeinflussen.
 *
 * @author Niklas Prell
 */

@Entity
public class Empfehlungsparameter {

    //Definition des gesamten Parameters, Zuordnung in der Datenbank ist als Kennung gespeichert
    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "kennung")
    private EmpfehlungsparameterDefinition definition;

    @Column(nullable = false)
    private double wert;

    //Parameterloser Konstruktor fuer JPA
    protected Empfehlungsparameter() {
        super();
    }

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

    public void setWert(double wert) {
        definition.pruefe(wert);
        this.wert = wert;
    }

    public double getStandardwert() {
        return definition.getStandardwert();
    }

    public String getBeschreibung() {
        return definition.getBeschreibung();
    }

    public void aufStandardZuruecksetzen() {
        setWert(definition.getStandardwert());
    }
}
