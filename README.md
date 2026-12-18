<p align="center">
  <img src="bibliotheksverwaltung/src/main/resources/META-INF/resources/icons/logo.png" alt="Readly Logo" width="120" />
</p>

<h1 align="center">Readly</h1>

<p align="center">
  <strong>Deine Bücher. Deine Geschichten. Dein Readly.</strong><br/>
  Webanwendung zur Bibliotheksverwaltung, Buchsuche und Autorenvernetzung.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white" alt="Java 25" />
  <img src="https://img.shields.io/badge/Spring%20Boot-4.1.2-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Vaadin-25.3.5-00B4F0?logo=vaadin&logoColor=white" alt="Vaadin" />
  <img src="https://img.shields.io/badge/PostgreSQL-Neon-4169E1?logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/Build-Maven-C71A36?logo=apachemaven&logoColor=white" alt="Maven" />
</p>

---

## Vorschau

<!-- Screenshot ablegen unter z. B. docs/screenshots/katalog.png und Kommentarzeichen entfernen:
![Readly Katalogansicht](docs/screenshots/katalog.png)
-->

---

## Inhaltsverzeichnis

1. [Technische Voraussetzungen](#1-technische-voraussetzungen)
2. [Abhängigkeiten und Technologien](#2-abhängigkeiten-und-technologien)
3. [Einstiegspunkt](#3-einstiegspunkt)
4. [Installation und Ausführung](#4-installation-und-ausführung)

---

## 1. Technische Voraussetzungen

Für die lokale Entwicklung, den Build-Prozess und den Betrieb der Webanwendung **Readly** sind folgende System- und Laufzeitvoraussetzungen erforderlich:

* **Java Development Kit (JDK):** Version 25 (konfiguriert als Ziel- und Quellversion in der `pom.xml`).
* **Build-Management:** Apache Maven (systemweit installiert über den Befehl `mvn`; ein projektspezifischer Maven-Wrapper ist nicht hinterlegt).
* **Internetverbindung (beim Erststart):** Erforderlich zum Herunterladen der Maven-Abhängigkeiten sowie zur automatischen Einrichtung der Frontend-Build-Tools (Node.js/Frontend-Bundle durch das Vaadin-Maven-Plugin) und zur Kommunikation mit den externen Diensten (Datenbank & SMTP-Server).
* **Datenbankzugang (PostgreSQL / Neon):** Die Anwendung nutzt eine cloudgehostete PostgreSQL-Datenbank (Neon) mit aktivierter SSL-Verschlüsselung (`sslmode=require`). Entsprechende Verbindungsdaten müssen vorliegen.
* **SMTP-Zugang (E-Mail-Versand):** Für Registrierungs- und Systembenachrichtigungen wird ein SMTP-Server auf Port `587` mit STARTTLS vorausgesetzt.
* **Webbrowser:** Ein aktueller, HTML5- und JavaScript-fähiger Browser (z. B. Google Chrome, Mozilla Firefox, Microsoft Edge oder Apple Safari).

---

## 2. Abhängigkeiten und Technologien

Die Anwendung basiert auf einer modernen Java-Enterprise-Architektur mit Spring Boot im Backend und Vaadin Flow für die serverseitig gerenderte Benutzeroberfläche. Alle Bibliotheken werden zentral über Maven (`pom.xml`) verwaltet:

| Technologie / Bibliothek | Version / Artefakt | Verwendungszweck im Projekt |
| :--- | :--- | :--- |
| **Spring Boot** | `4.1.2` (`spring-boot-starter-parent`) | Basis-Framework für Dependency Injection, Konfiguration und den eingebetteten Tomcat-Webserver. |
| **Vaadin Flow** | `25.3.5` (`vaadin-spring-boot-starter`, Lumo Theme) | Komponentenbasiertes Web-UI-Framework inklusive automatischem Frontend-Build (`vaadin-maven-plugin`). |
| **Line Awesome** | `2.1.0` (`org.parttio:line-awesome`) | Icon-Set für UI-Elemente und Navigationskomponenten. |
| **Spring Data JPA / Hibernate** | über Spring Boot Starter | Objektrelationales Mapping (ORM), Repository-Abstraktion sowie automatische Schema-Aktualisierung (`ddl-auto=update`). |
| **PostgreSQL & HikariCP** | `org.postgresql:postgresql` | Produktions- und Entwicklungsdatenbank (Neon) mit ressourcenschonendem Connection-Pooling (max. 3 Verbindungen). |
| **H2 Database** | `com.h2database:h2` | Eingebettete In-Memory-Datenbank für isolierte Test- und Entwicklungsszenarien. |
| **Spring Security** | `spring-boot-starter-security` | Authentifizierung, Passwortverschlüsselung, Sitzungsverwaltung und rollenbasierte Zugriffskontrolle (`USER`, `AUTHOR`, `ADMIN`). |
| **Spring Boot Mail** | `spring-boot-starter-mail` | Asynchroner/synchroner Versand von E-Mails über SMTP mit STARTTLS. |
| **Spring Boot Validation** | `spring-boot-starter-validation` | Bean-Validierung für Eingabeformulare und Entitäten. |
| **JUnit 5, Mockito & AssertJ** | `spring-boot-starter-test`, `browserless-test-spring` | Automatisierte Unit- und Komponententests für Geschäftslogik, Services und Vaadin-Views. |

---

## 3. Einstiegspunkt

Der zentrale Einstiegspunkt der Anwendung ist die Klasse `Application` im Hauptpaket `com.softwareprojekt.gruppe8` (`src/main/java/com/softwareprojekt/gruppe8/Application.java`):

* **Startklasse & `main`-Methode:** Die mit `@SpringBootApplication` annotierte Klasse startet über `SpringApplication.run(Application.class, args)` den Spring-Application-Context sowie den eingebetteten Tomcat-Server.
* **Globale UI-Konfiguration (`AppShellConfigurator`):** Über das Interface `AppShellConfigurator` konfiguriert die Klasse das globale Erscheinungsbild der Single-Page-Application, bindet das Vaadin-Lumo-Stylesheet sowie das eigene Stylesheet (`styles/styles.css`) ein und setzt das Anwendungs-Favicon (`icons/logo.png`).
* **Automatische Dateninitialisierung (`CommandLineRunner`):** Unmittelbar nach dem Start des Application-Contexts werden registrierte `CommandLineRunner`-Beans (wie z. B. `KatalogDataInitializer`) ausgeführt. Diese prüfen den aktuellen Datenbankbestand und importieren bei Bedarf idempotent die Initialdaten (Bücher, Autoren, Verlage und Genres aus `buecher_seed.csv`), ohne bereits vorhandene Einträge zu duplizieren.

---

## 4. Installation und Ausführung

### 1. Repository klonen und in das Projektverzeichnis wechseln

```bash
git clone <REPOSITORY-URL>
cd softwareprojekt-bibliotheksverwaltung/bibliotheksverwaltung
```

### 2. Umgebungsvariablen konfigurieren (`.env`)

Die sensiblen Zugangsdaten für die Datenbank und den E-Mail-Versand werden über Platzhalter in der `application.properties` geladen. Dazu liest Spring Boot automatisch eine `.env`-Datei im Projekt- bzw. Elternverzeichnis ein (`spring.config.import=optional:file:../.env[.properties],optional:file:.env[.properties]`).

Im Verzeichnis `bibliotheksverwaltung/` (oder dem übergeordneten Ordner) wird eine Datei namens `.env` mit folgendem Inhalt angelegt:

```properties
# Datenbankverbindung (PostgreSQL / Neon)
DB_HOST=<datenbank-host>
DB_NAME=<datenbank-name>
DB_USER=<datenbank-benutzer>
DB_PASSWORD=<datenbank-passwort>

# SMTP-Konfiguration (E-Mail-Versand)
MAIL_HOST=<smtp-server>
MAIL_USERNAME=<absender-email>
MAIL_PASSWORD=<smtp-passwort>

# Optional: Server-Port (Standard: 8080)
PORT=8080
```

*(Alternativ können diese Schlüssel-Wert-Paare direkt als Umgebungsvariablen in der Run-Configuration der IDE hinterlegt werden.)*

### 3. Abhängigkeiten laden und Tests ausführen (optional)

Um das Projekt zu kompilieren und die automatisierten Unit-Tests auszuführen:

```bash
mvn test
```

### 4. Anwendung starten

Da das Standard-Goal in der `pom.xml` bereits auf `spring-boot:run` konfiguriert ist, genügt zum Starten der Anwendung im Entwicklungsmodus der Aufruf:

```bash
mvn
```

*(Alternativ explizit über `mvn spring-boot:run` oder durch Ausführen der `main`-Methode in `Application.java` über die IDE.)*

### 5. Zugriff im Browser

Nach erfolgreichem Start öffnet Vaadin aufgrund der Einstellung `vaadin.launch-browser=true` automatisch den Standardbrowser unter der lokalen Adresse:

```text
http://localhost:8080
```

Der Buchkatalog sowie statische Ressourcen (wie lokale Buchcover unter `/images/covers/**`) sind unmittelbar ohne Anmeldung abrufbar; für persönliche Funktionen (Bibliothek, Bewertungen, Autorenprofil, Upload) steht die integrierte Registrierung und Anmeldung zur Verfügung.
