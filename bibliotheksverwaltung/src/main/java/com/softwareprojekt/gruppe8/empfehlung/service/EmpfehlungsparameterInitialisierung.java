package com.softwareprojekt.gruppe8.empfehlung.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;


/**
 * Legt beim Start der Anwendung alle Empfehlungsparameter an, die noch nicht in der Datenbank stehen.
 * Bereits gespeicherte Werte werden nicht überschrieben.
 *
 * @author Niklas Prell
 */
@Component
public class EmpfehlungsparameterInitialisierung implements ApplicationRunner {
    private final EmpfehlungsparameterService empfehlungsparameterService;

    /**
     * Erzeugt die Initialisierung.
     *
     * @param empfehlungsparameterService Service, der die fehlenden Parameter anlegt
     */
    public EmpfehlungsparameterInitialisierung(EmpfehlungsparameterService empfehlungsparameterService) {
        this.empfehlungsparameterService = empfehlungsparameterService;
    }

    /**
     * Wird von Spring Boot einmalig nach dem Start aufgerufen und legt die fehlenden Parameter an.
     *
     * @param args Startargumente der Anwendung (hier nicht relevant)
     */
    @Override
    public void run(ApplicationArguments args) {
        empfehlungsparameterService.fehlendeParameterAnlegen();
    }
}
