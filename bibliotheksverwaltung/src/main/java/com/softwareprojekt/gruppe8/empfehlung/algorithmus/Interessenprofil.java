package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Beschreibt anhand von Gewichten für Genres und Autoren, wie stark ein Benutzer diese bevorzugt.
 * <p>
 * Die Gewichte entstehen aus folgenden Empfehlungsparameterwerten:
 * <ul>
 *     <li>Lieblingsgenres: Startwert {@code STARTWERT_LIEBLINGSGENRE}</li>
 *     <li>Like: + {@code DAUMEN_HOCH_GENRE} für jedes Genre und + {@code DAUMEN_HOCH_AUTOR} für jeden Autor des Buches</li>
 *     <li>Dislike: − {@code DAUMEN_RUNTER_GENRE} für jedes Genre und − {@code DAUMEN_RUNTER_AUTOR} für jeden Autor des Buches</li>
 *     <li>Gefolgte Autoren: + {@code BONUS_GEFOLGTER_AUTOR}</li>
 *     <li>Ältere Bewertungen verlieren an Gewicht: Nach {@code HALBWERTSZEIT_BEWERTUNG} Karten seit der letzten Bewertung
 *     des Buches zählen sie nur noch halb so stark.</li>
 *     <li>Übersprungene Bücher haben keinen Einfluss.</li>
 * </ul>
 * Jedes Gewicht wird am Ende auf den Bereich zwischen {@code GEWICHT_MIN} und {@code GEWICHT_MAX} begrenzt.
 * <p>
 * Das Profil wird für jede Empfehlungsrunde neu aus dem Verlauf berechnet und nicht gespeichert. Dadurch ist es
 * immer aktuell und Parameteränderungen wirken ab der nächsten Empfehlungsrunde.
 *
 * @author Niklas Prell
 */
public class Interessenprofil {
    private final Map<Long, Double> genreGewichte = new HashMap<>();
    private final Map<Long, Double> autorGewichte = new HashMap<>();

    /**
     * Berechnet die Gewichte aus Lieblingsgenres, Bewertungen und gefolgten Autoren des Benutzers.
     *
     * @param input     Bücher, Verlauf, Lieblingsgenres und gefolgte Autoren des Benutzers
     * @param parameter aktuelle Werte aller Empfehlungsparameter; jeder Parameter muss enthalten sein
     */
    public Interessenprofil(AlgorithmusInput input, Map<EmpfehlungsparameterDefinition, Double> parameter) {
        //Lieblingsgenres
        for (Long genreId : input.lieblingsgenreIds()) {
            summiereGewichte(genreGewichte, genreId, parameter.get(EmpfehlungsparameterDefinition.STARTWERT_LIEBLINGSGENRE));
        }

        //Bewertungen vorheriger Empfehlungen
        for (BuchInfo buch : input.alleBuecher()) {
            double genreWert;
            double autorWert;
            if (input.verlauf().hatFeedback(buch.id(), Feedback.LIKE)) {
                genreWert = parameter.get(EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE);
                autorWert = parameter.get(EmpfehlungsparameterDefinition.DAUMEN_HOCH_AUTOR);
            } else if (input.verlauf().hatFeedback(buch.id(), Feedback.DISLIKE)) {
                genreWert = -(parameter.get(EmpfehlungsparameterDefinition.DAUMEN_RUNTER_GENRE));
                autorWert = -(parameter.get(EmpfehlungsparameterDefinition.DAUMEN_RUNTER_AUTOR));
            } else {
                continue; //Übersprungene Bücher oder nie empfohlene Bücher
            }
            int alterBewertung = input.naechstePosition() - input.verlauf().bewertungsPosition(buch.id());
            double verfallFaktor = Math.pow(0.5, alterBewertung / parameter.get(EmpfehlungsparameterDefinition.HALBWERTSZEIT_BEWERTUNG));
            genreWert *= verfallFaktor;
            autorWert *= verfallFaktor;
            for (Long genreId : buch.genres().keySet()) {
                summiereGewichte(genreGewichte, genreId, genreWert);
            }
            for (Long autorId : buch.autoren().keySet()) {
                summiereGewichte(autorGewichte, autorId, autorWert);
            }
        }

        //Gefolgte Autoren
        for (Long autorId : input.gefolgteAutorIds()) {
            summiereGewichte(autorGewichte, autorId, parameter.get(EmpfehlungsparameterDefinition.BONUS_GEFOLGTER_AUTOR));
        }

        //Begrenzen der Gewichte
        double min = parameter.get(EmpfehlungsparameterDefinition.GEWICHT_MIN);
        double max = parameter.get(EmpfehlungsparameterDefinition.GEWICHT_MAX);
        genreGewichte.replaceAll((id, gewicht) -> begrenze(gewicht, min, max));
        autorGewichte.replaceAll((id, gewicht) -> begrenze(gewicht, min, max));
    }

    /**
     * Liefert das Gewicht eines Genres.
     *
     * @param genreId ID des Genres
     * @return Gewicht des Genres; 0, wenn es kein Ereignis zu diesem Genre gibt
     */
    public double getGenreGewicht(Long genreId) {
        return genreGewichte.getOrDefault(genreId, 0.0);
    }

    /**
     * Liefert das Gewicht eines Autors.
     *
     * @param autorId ID des Autors
     * @return Gewicht des Autors; 0, wenn es kein Ereignis zu diesem Autor gibt
     */
    public double getAutorGewicht(Long autorId) {
        return autorGewichte.getOrDefault(autorId, 0.0);
    }

    /**
     * Berechnet den Durchschnitt der Gewichte aller Genres eines Buches.
     * Genres ohne Ereignis zählen mit 0.
     *
     * @param buch das Buch
     * @return durchschnittliches Genregewicht; 0, wenn das Buch keine Genres hat
     */
    public double getGenreDurchschnitt(BuchInfo buch) {
        double genreSumme = 0.0;
        Set<Long> buchGenres = buch.genres().keySet();
        if (buchGenres.isEmpty()) {
            return 0.0;
        }
        for (Long genreId : buchGenres) {
            genreSumme += getGenreGewicht(genreId);
        }
        return genreSumme / buchGenres.size();
    }

    /**
     * Berechnet den Durchschnitt der Gewichte aller Autoren eines Buches.
     * Autoren ohne Ereignis zählen mit 0.
     *
     * @param buch das Buch
     * @return durchschnittliches Autorgewicht; 0, wenn das Buch keine Autoren hat
     */
    public double getAutorDurchschnitt(BuchInfo buch) {
        double autorSumme = 0.0;
        Set<Long> buchAutoren = buch.autoren().keySet();
        if (buchAutoren.isEmpty()) {
            return 0.0;
        }
        for (Long autorId : buchAutoren) {
            autorSumme += getAutorGewicht(autorId);
        }
        return autorSumme / buchAutoren.size();
    }

    /**
     * Prüft, ob alle Genres und Autoren eines Buches dem Benutzer unbekannt sind.
     * Ein Genre oder Autor gilt als bekannt, sobald es irgendein Ereignis dazu gibt, also auch über ein
     * Lieblingsgenre oder einen gefolgten Autor, nicht nur über Bewertungen.
     *
     * @param buch das zu prüfende Buch
     * @return {@code true}, wenn keines der Genres und keiner der Autoren bekannt ist
     */
    public boolean istUnbekannt(BuchInfo buch) {
        for (Long genreId : buch.genres().keySet()) {
            if (genreGewichte.containsKey(genreId)) {
                return false;
            }
        }
        for (Long autorId : buch.autoren().keySet()) {
            if (autorGewichte.containsKey(autorId)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ermittelt das Genre eines Buches mit dem höchsten Gewicht.
     *
     * @param buch das Buch
     * @return ID des stärksten Genres; leer, wenn das Buch keine Genres hat
     */
    public Optional<Long> getStaerkstesGenre(BuchInfo buch) {
        return buch.genres().entrySet().stream()
                .max(Comparator.comparingDouble(eintrag -> getGenreGewicht(eintrag.getKey())))
                .map(Map.Entry::getKey);
    }

    /**
     * Ermittelt den Autor eines Buches mit dem höchsten Gewicht.
     *
     * @param buch das Buch
     * @return ID des stärksten Autors; leer, wenn das Buch keine Autoren hat
     */
    public Optional<Long> getStaerkstenAutor(BuchInfo buch) {
        return buch.autoren().entrySet().stream()
                .max(Comparator.comparingDouble(eintrag -> getAutorGewicht(eintrag.getKey())))
                .map(Map.Entry::getKey);
    }

    private void summiereGewichte(Map<Long, Double> gewichte, Long id, double gewicht) {
        gewichte.merge(id, gewicht, Double::sum);
    }

    private double begrenze(double ursprungsWert, double min, double max) {
        if (ursprungsWert < min) {
            return min;
        } else if (ursprungsWert > max) {
            return max;
        } else {
            return ursprungsWert;
        }
    }
}
