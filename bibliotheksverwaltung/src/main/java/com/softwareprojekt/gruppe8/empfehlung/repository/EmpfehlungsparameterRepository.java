package com.softwareprojekt.gruppe8.empfehlung.repository;

import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlungsparameter;
import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import org.springframework.data.repository.ListCrudRepository;

import java.util.List;

/**
 * Speichert und lädt die Empfehlungsparameter.
 *
 * @author Niklas Prell
 */

public interface EmpfehlungsparameterRepository extends ListCrudRepository<Empfehlungsparameter, EmpfehlungsparameterDefinition> {
    List<Empfehlungsparameter> findAllByOrderByDefinitionAsc();
}
