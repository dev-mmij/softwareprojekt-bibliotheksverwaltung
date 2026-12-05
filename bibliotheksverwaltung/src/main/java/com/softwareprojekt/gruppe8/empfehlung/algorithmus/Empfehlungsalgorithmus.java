package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.domain.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.domain.Feedback;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Berechnet die nächste Runde an Buchempfehlungen für einen Benutzer.
 * Dafür werden als Grundlage das Interessenprofil des Benutzers, das aus seinem Verlauf an vergangenen Empfehlungen,
 * seinen Lieblingsgenres und gefolgten Autoren berechnet wird, sowie die aktuellen Empfehlungsparameterwerte verwendet.
 * <p>
 * Zunächst werden dafür die Kandidaten bestimmt, die für eine neue Runde an Buchempfehlungen infrage kommen, und für jeden
 * dieser Kandidaten ein Passungswert als Score berechnet. Hieraus wird die Runde zusammengestellt, wobei je nach Verfügbarkeit
 * einzelne Buchempfehlungen innerhalb einer Runde als Entdeckungsplätze mit bisher unbekannten Genres und Autoren
 * reserviert wird. Jeder Vorschlag erhält zusätzlich eine Begründung.
 * <p>
 * Die Klasse ist unabhängig von Spring Boot und der Datenbank, damit sie mit einfachen Unit-Tests geprüft werden kann.
 * Aus diesem Grund wird der Zufallsgenerator, der für die Score-Berechnung benötigt wird, von außen übergeben.
 *
 * @author Niklas Prell
 */
public class Empfehlungsalgorithmus {
    private static final int KARTEN_PRO_RUNDE = 10;
    private Random zufall;

    /**
     * Erzeugt einen Empfehlungsalgorithmus mit dem übergebenen Zufallsgenerator.
     *
     * @param zufall Zufallsgenerator für den Zufallsanteil in der Score-Berechnung
     */
    public Empfehlungsalgorithmus(Random zufall) {
        this.zufall = zufall;
    }


    /**
     * Berechnet die Vorschläge für die nächste Empfehlungsrunde.
     * Die Vorschläge sind nach ihrer Position sortiert, die bei {@code input.naechstePosition()} beginnt.
     *
     * @param input     Bücher, Verlauf, Lieblingsgenres, gefolgte Autoren und ausgeschlossene Bücher des Benutzers
     * @param parameter aktuelle Werte aller Empfehlungsparameter (jeder Paramter muss enthalten sein)
     * @return Höchstens {@value #KARTEN_PRO_RUNDE} Vorschläge. Es werden weniger oder keine geliefert, wenn nicht genug Bücher infrage kommen
     */
    public List<Vorschlag> generiereNaechsteEmpfehlungsrunde(AlgorithmusInput input, Map<EmpfehlungsparameterDefinition, Double> parameter) {
        Interessenprofil interessenprofil = new Interessenprofil(input, parameter);
        List<Kandidat> kandidaten = bestimmeKandidaten(input, parameter, interessenprofil);
        return generiereVorschlaege(kandidaten, interessenprofil, input, parameter, input.naechstePosition());
    }

    /**
     * Bestimmt alle Bücher, die für die Empfehlungsgenerierung infrage kommen, und berechnet ihren Score.
     * Ausgeschlossene und Bücher mit Dislike fallen weg. Kürzlich empfohlene Bücher
     * kommen nur dazu, wenn sonst nicht genug Kandidaten für eine Runde da sind. Aufgefüllt wird bis zur Rundengröße
     * von {@value #KARTEN_PRO_RUNDE}, wobei die Bücher bevorzugt werden, deren letzte Empfehlung am längsten zurückliegt.
     *
     * @param input            Bücher, Verlauf, Lieblingsgenres, gefolgte Autoren und ausgeschlossene Bücher des Benutzers
     * @param parameter        aktuelle Werte aller Empfehlungsparameter (jeder Paramter muss enthalten sein)
     * @param interessenprofil Gewichte der Genres und Autoren für den Benutzer
     * @return Kandidaten mit ihrer Klasse und Score; leer, wenn alle Bücher ausgeschlossen sind oder mit Dislike bewertet wurden
     */
    private List<Kandidat> bestimmeKandidaten(AlgorithmusInput input, Map<EmpfehlungsparameterDefinition, Double> parameter, Interessenprofil interessenprofil) {
        Verlauf verlauf = input.verlauf();
        List<Kandidat> kandidaten = new ArrayList<>();
        List<Kandidat> eventuelleKandidaten = new ArrayList<>();
        int mindestabstand = parameter.get(EmpfehlungsparameterDefinition.MINDESTABSTAND_WIEDERHOLUNG).intValue();
        for (BuchInfo buch : input.alleBuecher()) {
            if (!input.ausgeschlosseneBuchIds().contains(buch.id()) && !verlauf.hatFeedback(buch.id(), Feedback.DISLIKE)) {
                Kandidatenklasse klasse = bestimmeKlasse(buch, verlauf);
                double score = berechneEmpfehlungScore(buch, klasse, interessenprofil, parameter);
                Kandidat kandidat = new Kandidat(buch, klasse, score);
                if (!verlauf.wurdeKuerzlichEmpfohlen(buch.id(), input.naechstePosition(), mindestabstand)) {
                    kandidaten.add(kandidat);
                } else {
                    eventuelleKandidaten.add(kandidat);
                }
            }
        }
        if (kandidaten.size() < KARTEN_PRO_RUNDE) {
            int fehlendeAnzahlAnBuechern = KARTEN_PRO_RUNDE - kandidaten.size();
            eventuelleKandidaten.sort(Comparator.comparing(kandidat -> verlauf.letztePosition(kandidat.buch().id())));
            for (Kandidat fallbackKandidat : eventuelleKandidaten) {
                if (fehlendeAnzahlAnBuechern <= 0) {
                    break;
                }
                kandidaten.add(fallbackKandidat);
                fehlendeAnzahlAnBuechern--;
            }
        }
        return kandidaten;
    }

    /**
     * Ordnet ein Buch anhand des Verlaufs einer Kandidatenklasse zu:
     * <ul>
     *   <li>{@code NEU}: Das Buch wurde noch nie empfohlen.</li>
     *   <li>{@code GELIKED}: Das Buch wurde bereits empfohlen und zuletzt mit Like bewertet.</li>
     *   <li>{@code UEBERSPRUNGEN}: Das Buch wurde bereits empfohlen, ist aber aktuell nicht bewertet.</li>
     * </ul>
     * Abgelehnte Bücher werden vorher aussortiert und erreichen diese Methode nicht.
     *
     * @param buch    das zu klassifizierende Buch
     * @param verlauf bisherige Empfehlungen des Benutzers
     * @return Kandidatenklasse des Buches
     */
    private Kandidatenklasse bestimmeKlasse(BuchInfo buch, Verlauf verlauf) {
        if (!verlauf.wurdeEmpfohlen(buch.id())) {
            return Kandidatenklasse.NEU;
        } else if (verlauf.hatFeedback(buch.id(), Feedback.LIKE)) {
            return Kandidatenklasse.GELIKED;
        } else {
            return Kandidatenklasse.UEBERSPRUNGEN;
        }
    }

    /**
     * Berechnet einen Zahlenwert, wie gut ein Buch zum erstellten Interessensprofil passt.
     * <p>
     * Formel zur Score-Berechnung:
     * <p>
     * Score = Ø Genregewicht + ANTEIL_AUTOR × Ø Autorgewicht + Klassenanpassung + Zufall
     *
     * @param buch             das zu bewertende Buch
     * @param klasse           Kandidatenklasse des Buches
     * @param interessenprofil Gewichte der Genres und Autoren für den Benutzer
     * @param parameter        aktuelle Werte aller Empfehlungsparameter
     * @return Score des Buches: je höher der Wert, desto besser die Passung für den Benutzer
     */
    private double berechneEmpfehlungScore(BuchInfo buch, Kandidatenklasse klasse, Interessenprofil interessenprofil, Map<EmpfehlungsparameterDefinition, Double> parameter) {
        double klassenAnteil = switch (klasse) {
            case NEU -> parameter.get(EmpfehlungsparameterDefinition.BONUS_NEU);
            case UEBERSPRUNGEN -> -parameter.get(EmpfehlungsparameterDefinition.ABZUG_UEBERSPRUNGENE);
            case GELIKED -> -parameter.get(EmpfehlungsparameterDefinition.ABZUG_GELIKED);
        };
        double anteilAutor = parameter.get(EmpfehlungsparameterDefinition.ANTEIL_AUTOR);
        double maximalerZufall = parameter.get(EmpfehlungsparameterDefinition.ZUFALL_MAX);
        double zufallsWert = zufall.nextDouble() * maximalerZufall; // Verhindert Exception, wenn der Wert für den maximalen Zufall 0 ist
        return interessenprofil.getGenreDurchschnitt(buch) + anteilAutor * interessenprofil.getAutorDurchschnitt(buch) + klassenAnteil + zufallsWert;
    }

    /**
     * Stellt aus den Kandidaten eine Empfehlungsrunde zusammen.
     * Normale Plätze erhalten den Kandidaten mit dem höchsten verbleibenden Score, dessen Autoren in dieser Runde
     * noch nicht {@code EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_AUTOR} Bücher haben. Haben alle
     * verbleibenden Kandidaten diese Grenze bereits erreich, wird der beste verbleibende Kandidat gewählt.
     * Auf Entdeckungsplätzen wird stattdessen der beste neue Kandidat gewählt, dessen Genres und
     * Autoren dem Benutzer noch unbekannt sind.
     * Gibt es keinen solchen, wird der Platz normal besetzt.
     * Jeder Vorschlag erhält eine Begründung.
     *
     * @param kandidaten       Kandidaten mit Klasse und Score
     * @param interessenprofil Gewichte der Genres und Autoren für den Benutzer
     * @param input            Eingabedaten der Runde, für die Begründung benötigt
     * @param parameter        aktuelle Werte aller Empfehlungsparameter
     * @param naechstePosition Position des ersten Vorschlags dieser Runde
     * @return Vorschläge in der Reihenfolge ihrer Position
     */
    private List<Vorschlag> generiereVorschlaege(List<Kandidat> kandidaten, Interessenprofil interessenprofil, AlgorithmusInput input, Map<EmpfehlungsparameterDefinition, Double> parameter, int naechstePosition) {
        List<Vorschlag> vorschlaege = new ArrayList<>();
        List<Kandidat> sortierteKandidaten = kandidaten.stream().sorted(Comparator.comparing(Kandidat::empfehlungScore, Comparator.reverseOrder()))
                .collect(Collectors.toCollection(ArrayList::new));
        List<Integer> explorationspositionen = berechneEntdeckungsplaetze(parameter.get(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE).intValue());
        BegruendungsErmittlung begruendungsErmittlung = new BegruendungsErmittlung(interessenprofil, input, parameter.get(EmpfehlungsparameterDefinition.ANTEIL_AUTOR));
        Map<Long, Integer> anzahlProAutor = new HashMap<>();
        int maxProAutor = parameter.get(EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_AUTOR).intValue();

        for (int platz = 1; platz <= KARTEN_PRO_RUNDE && !sortierteKandidaten.isEmpty(); platz++) {
            Kandidat kandidat = null;
            if (explorationspositionen.contains(platz)) {
                kandidat = liefereErstenUnbekanntenKandidat(sortierteKandidaten, interessenprofil);
            }
            boolean istExploration = kandidat != null;
            if (kandidat == null) {
                kandidat = liefereErstenErlaubtenKandidat(sortierteKandidaten, anzahlProAutor, maxProAutor);
            }
            for (Long autorId : kandidat.buch().autoren().keySet()) {
                anzahlProAutor.put(autorId, anzahlProAutor.getOrDefault(autorId, 0) + 1);
            }
            Begruendung begruendung = begruendungsErmittlung.bestimme(kandidat, istExploration);
            Vorschlag vorschlag = new Vorschlag(kandidat.buch().id(), naechstePosition + platz - 1,
                    kandidat.empfehlungScore(), begruendung, istExploration);
            vorschlaege.add(vorschlag);
        }
        return vorschlaege;
    }

    /**
     * Berechnet die Positionen innerhalb einer Runde, die mit Entdeckungsempfehlungen besetzt werden.
     * Die Runde wird in {@code anzahl + 1} gleich große Abschnitte geteilt, sodass die Entdeckungsplätze
     * gleichmäßig verteilt sind:
     * <p>
     * Position_i = i × KARTEN_PRO_RUNDE / (anzahl + 1) für i = 1 … anzahl
     * <p>
     *
     * @param anzahl Anzahl der Entdeckungsplätze pro Runde
     * @return Positionen der Entdeckungsplätze innerhalb der Runde, beginnend bei 1
     */
    private List<Integer> berechneEntdeckungsplaetze(int anzahl) {
        List<Integer> positionen = new ArrayList<>();
        for (int i = 1; i <= anzahl; i++) {
            int position = (int) Math.ceil(i * (double) KARTEN_PRO_RUNDE / (anzahl + 1));
            positionen.add(position);
        }
        return positionen;
    }

    /**
     * Sucht den besten neuen Kandidaten, dessen Genres und Autoren dem Benutzer noch unbekannt sind,
     * und entfernt ihn aus der Liste. Wird für die Besetzung der Entdeckungsplätze verwendet. Hierbei gilt ein
     * Genre oder Autor als bekannt, sobald er ein Gewicht hat.
     *
     * @param kandidaten       nach Score absteigend sortierte Kandidaten. Der gefundene Kandidat wird daraus entfernt.
     * @param interessenprofil Gewichte der Genres und Autoren
     * @return der gefundene Kandidat oder {@code null}, wenn es keinen passenden gibt
     */
    private Kandidat liefereErstenUnbekanntenKandidat(List<Kandidat> kandidaten, Interessenprofil interessenprofil) {
        for (Kandidat kandidat : kandidaten) {
            if (interessenprofil.istUnbekannt(kandidat.buch()) && kandidat.klasse() == Kandidatenklasse.NEU) {
                kandidaten.remove(kandidat);
                return kandidat;
            }
        }
        return null;
    }

    /**
     * Sucht den besten Kandidaten, dessen Autoren in dieser Runde noch nicht die Höchstanzahl erreicht haben,
     * und entfernt ihn aus der Liste der Kandidaten.
     * Gibt es keinen solchen Kandidaten, wird der beste verbleibende Kandidat genommen.
     *
     * @param kandidaten     nach Score absteigend sortierte Kandidaten. Der gefundene Kandidat wird daraus entfernt
     * @param anzahlProAutor bisherige Anzahl an Büchern je Autor in dieser Runde
     * @param maxProAutor    erlaubte Höchstanzahl an Büchern je Autor und Runde
     * @return der gewählte Kandidat
     */
    private Kandidat liefereErstenErlaubtenKandidat(List<Kandidat> kandidaten, Map<Long, Integer> anzahlProAutor, int maxProAutor) {
        Kandidat erlaubterKandidat = kandidaten.stream()
                .filter(kandidat -> kandidat.buch().autoren().keySet().stream()
                        .allMatch(autorId -> anzahlProAutor.getOrDefault(autorId, 0) < maxProAutor))
                .findFirst()
                .orElse(kandidaten.getFirst());
        kandidaten.remove(erlaubterKandidat);
        return erlaubterKandidat;
    }
}
