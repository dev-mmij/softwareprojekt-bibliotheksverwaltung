package com.softwareprojekt.gruppe8.empfehlung.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class EmpfehlungsparameterInitialisierung implements ApplicationRunner {
    private final EmpfehlungsparameterService empfehlungsparameterService;

    public EmpfehlungsparameterInitialisierung(EmpfehlungsparameterService empfehlungsparameterService) {
        this.empfehlungsparameterService = empfehlungsparameterService;
    }

    @Override
    public void run(ApplicationArguments args) {
        empfehlungsparameterService.fehlendeParameterAnlegen();
    }
}
