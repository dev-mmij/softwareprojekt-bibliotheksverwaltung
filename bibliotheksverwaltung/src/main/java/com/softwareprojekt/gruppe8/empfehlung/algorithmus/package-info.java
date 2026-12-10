/**
 * Empfehlungsalgorithmus der Empfehlungsseite.
 * Durch die Implementierung eigener Datentypen, die sich vor allem auf die IDs der tatsächlichen Entitäten beziehen,
 * ist der Algorithmus vollständig unabhängig von Spring Boot und der Datenbank.
 * Aus dem Entity-Paket werden nur die Enums Feedback und EmpfehlungsparameterDefinition verwendet, die keine
 * JPA-Annotationen haben.
 * Empfehlungen werden berechnet aus dem Interessenprofil
 * des Benutzers und den Empfehlungsparametern, ergänzt um Begründungen.
 */

package com.softwareprojekt.gruppe8.empfehlung.algorithmus;