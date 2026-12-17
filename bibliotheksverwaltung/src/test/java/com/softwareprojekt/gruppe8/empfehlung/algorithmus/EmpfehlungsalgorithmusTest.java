package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet den Empfehlungsalgorithmus durch Unit-Tests mit fest definierten Testdaten, damit die Ergebnisse
 * möglichst nachvollziehbar sind.
 *
 * @author Niklas Prell
 */
class EmpfehlungsalgorithmusTest {
    // Autoren-Testdaten
    private static final Long JK_ROWLING = 10L, KING = 11L, COLLINS = 12L, TOLKIEN = 13L, MCFADDEN = 14L;

    // Genre-Testdaten
    private static final Long FANTASY = 1L, KRIMI = 2L, ABENTEUER = 3L, HORROR = 4L, THRILLER = 5L, DYSTOPIE = 6L;

    // Bücher-Testdaten
    private static final Long ES_ID = 100L, HOBBIT_ID = 101L, HUNGER_GAMES_ID = 102L, HARRY_POTTER_ID = 104L, WENN_SIE_WUESSTE_ID = 105L,
            FRIEDHOF_DER_KUSCHELTIERE_ID = 106L, SHINING_ID = 107L, CARRIE_ID = 108L, REVIVAL_ID = 109L, CUJO_ID = 110L,
            CHRISTINE_ID = 111L;

    private BuchInfo hobbit;
    private BuchInfo es;
    private BuchInfo hungerGames;
    private BuchInfo harryPotter;
    private BuchInfo wennSieWuesste;
    private BuchInfo friedhofDerKuscheltiere;
    private BuchInfo shining;
    private BuchInfo carrie;
    private BuchInfo revival;
    private BuchInfo cujo;
    private BuchInfo christine;

    // Empfehlungsalgorithmus
    private Empfehlungsalgorithmus algorithmus;

    // Empfehlungsparameter
    private Map<EmpfehlungsparameterDefinition, Double> parameter;

    /**
     * Erzeugt vor jedem Test den Algorithmus, feste Parameterwerte und die Testbücher.
     */
    @BeforeEach
    void setUp() {
        algorithmus = new Empfehlungsalgorithmus(new Random());

        // Änderbare Map der Parameter, damit einzelne Tests andere Werte einsetzen können
        parameter = new HashMap<>();
        parameter.put(EmpfehlungsparameterDefinition.STARTWERT_LIEBLINGSGENRE, 0.5);
        parameter.put(EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE, 0.1);
        parameter.put(EmpfehlungsparameterDefinition.DAUMEN_HOCH_AUTOR, 0.15);
        parameter.put(EmpfehlungsparameterDefinition.DAUMEN_RUNTER_GENRE, 0.05);
        parameter.put(EmpfehlungsparameterDefinition.DAUMEN_RUNTER_AUTOR, 0.05);
        parameter.put(EmpfehlungsparameterDefinition.BONUS_GEFOLGTER_AUTOR, 0.25);
        parameter.put(EmpfehlungsparameterDefinition.GEWICHT_MIN, -1.0);
        parameter.put(EmpfehlungsparameterDefinition.GEWICHT_MAX, 1.0);
        parameter.put(EmpfehlungsparameterDefinition.ANTEIL_AUTOR, 0.3);
        parameter.put(EmpfehlungsparameterDefinition.ZUFALL_MAX, 0.0);
        parameter.put(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE, 0.0);
        parameter.put(EmpfehlungsparameterDefinition.MINDESTABSTAND_WIEDERHOLUNG, 20.0);
        parameter.put(EmpfehlungsparameterDefinition.BONUS_NEU, 0.3);
        parameter.put(EmpfehlungsparameterDefinition.ABZUG_UEBERSPRUNGENE, 0.2);
        parameter.put(EmpfehlungsparameterDefinition.ABZUG_GELIKED, 0.5);
        parameter.put(EmpfehlungsparameterDefinition.HALBWERTSZEIT_BEWERTUNG, Double.POSITIVE_INFINITY); //Nicht-Beachten der Halbwertszeit bei den Tests
        parameter.put(EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_AUTOR, 2.0);
        parameter.put(EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_GENRE, 4.0);

        // Initialisieren der Bücher
        hobbit = new BuchInfo(HOBBIT_ID, "Der Hobbit", Map.of(FANTASY, "Fantasy", ABENTEUER, "Abenteuer"),
                Map.of(TOLKIEN, "Tolkien"));
        es = new BuchInfo(ES_ID, "ES", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        hungerGames = new BuchInfo(HUNGER_GAMES_ID, "Die Tribute von Panem", Map.of(FANTASY, "Fantasy", DYSTOPIE, "Dystopie"),
                Map.of(COLLINS, "Collins"));
        harryPotter = new BuchInfo(HARRY_POTTER_ID, "Harry Potter", Map.of(FANTASY, "Fantasy"), Map.of(JK_ROWLING, "J.K Rowling"));
        wennSieWuesste = new BuchInfo(WENN_SIE_WUESSTE_ID, "Wenn Sie wuesste", Map.of(THRILLER, "Thriller"), Map.of(MCFADDEN, "McFadden"));
        friedhofDerKuscheltiere = new BuchInfo(FRIEDHOF_DER_KUSCHELTIERE_ID, "Friedhof der Kuscheltiere", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        shining = new BuchInfo(SHINING_ID, "Shining", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        carrie = new BuchInfo(CARRIE_ID, "Carrie", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        revival = new BuchInfo(REVIVAL_ID, "Revival", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        cujo = new BuchInfo(CUJO_ID, "Cujo", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        christine = new BuchInfo(CHRISTINE_ID, "Christine", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
    }

    /**
     * Liefert die Buch-IDs der Vorschläge in ihrer Reihenfolge.
     *
     * @param vorschlaege Vorschläge des Algorithmus
     * @return Buch-IDs der Vorschläge
     */
    private List<Long> getVorschlaegeIds(List<Vorschlag> vorschlaege) {
        return vorschlaege.stream().map(Vorschlag::buchId).toList();
    }

    @Test
    void schliesstNichtGemochteUndAusgeschlosseneBuecherAus() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste),
                new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 1)),
                        List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.DISLIKE, 1))),
                Set.of(),
                Set.of(),
                Set.of(ES_ID), //Ausgeschlossenes Buch
                11);

        List<Long> vorschlaegeIds = getVorschlaegeIds(algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter));

        assertEquals(Set.of(HUNGER_GAMES_ID, HARRY_POTTER_ID, WENN_SIE_WUESSTE_ID), new HashSet<>(vorschlaegeIds));
    }

    @Test
    void klasseEntscheidetBeiAehnlicherPassung() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(harryPotter, es, wennSieWuesste),
                new Verlauf(List.of(new VerlaufEintrag(HARRY_POTTER_ID, 1),
                        new VerlaufEintrag(ES_ID, 2)),
                        List.of(new FeedbackEintrag(HARRY_POTTER_ID, Feedback.LIKE, 1))),
                Set.of(),
                Set.of(),
                Set.of(),
                11);

        List<Long> vorschlaegeIds = getVorschlaegeIds(algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter));

        // Keines der Bücher passt deutlich besser, daher entscheidet die Kandidatenklasse
        assertEquals(List.of(WENN_SIE_WUESSTE_ID, ES_ID, HARRY_POTTER_ID), vorschlaegeIds);
    }

    @Test
    void sortiertInnerhalbEinerKlasseNachScore() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(es, hungerGames),
                new Verlauf(List.of(), List.of()),
                Set.of(DYSTOPIE),
                Set.of(),
                Set.of(),
                1);

        List<Long> vorschlaegeIds = getVorschlaegeIds(algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter));

        // Beide Bücher sind neu, daher beeinflusst das Lieblingsgenre hier die Reihenfolge
        assertEquals(List.of(HUNGER_GAMES_ID, ES_ID), vorschlaegeIds);
    }

    @Test
    void vergibtPositionenAbNaechsterPosition() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste),
                new Verlauf(List.of(), List.of()),
                Set.of(),
                Set.of(),
                Set.of(),
                1);

        List<Integer> positionen = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().map(Vorschlag::position).toList();

        assertEquals(List.of(1, 2, 3, 4, 5), positionen);
    }

    @Test
    void setztExplorationAufBerechnetePlaetze() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine),
                new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 1)),
                        List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.LIKE, 1))),
                Set.of(),
                Set.of(),
                Set.of(),
                11);

        parameter.put(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE, 2.0);

        List<Integer> explorationspositionen = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().filter(Vorschlag::istExploration).map(Vorschlag::position).toList();

        // Bei 2 Entdeckungsplätzen liegen sie auf Platz 4 und 7 der Runde, also hier ab Position 11 bei 14 und 17
        assertEquals(List.of(14, 17), explorationspositionen);
    }

    @Test
    void fuelltEntdeckungsplaetzeNormalOhneUnbekannteBuecher() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine),
                new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 1),
                        new VerlaufEintrag(ES_ID, 2),
                        new VerlaufEintrag(HUNGER_GAMES_ID, 3),
                        new VerlaufEintrag(HARRY_POTTER_ID, 4),
                        new VerlaufEintrag(WENN_SIE_WUESSTE_ID, 5)),
                        List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.LIKE, 1),
                                new FeedbackEintrag(ES_ID, Feedback.LIKE, 2),
                                new FeedbackEintrag(HUNGER_GAMES_ID, Feedback.LIKE, 3),
                                new FeedbackEintrag(HARRY_POTTER_ID, Feedback.LIKE, 4),
                                new FeedbackEintrag(WENN_SIE_WUESSTE_ID, Feedback.LIKE, 5))),
                Set.of(),
                Set.of(),
                Set.of(),
                11);

        parameter.put(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE, 2.0);

        int anzahlExploration = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().filter(Vorschlag::istExploration).toList().size();

        // Durch die Likes sind alle Genres und Autoren der Testbücher bekannt, es gibt also keine Entdeckung
        assertEquals(0, anzahlExploration);
    }

    @Test
    void sperrtKuerzlichEmpfohleneBuecher() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine),
                new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 1)),
                        List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.LIKE, 1))),
                Set.of(),
                Set.of(),
                Set.of(),
                11);

        List<Long> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().map(Vorschlag::buchId).toList();

        // Der Hobbit wurde vor 10 Karten empfohlen, liegt also nicht außerhalb des Mindestabstands
        assertFalse(vorschlaege.contains(HOBBIT_ID));
    }

    @Test
    void hebtSperreAufWennZuWenigeKandidaten() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo),
                new Verlauf(List.of(new VerlaufEintrag(HOBBIT_ID, 1)),
                        List.of(new FeedbackEintrag(HOBBIT_ID, Feedback.LIKE, 1))),
                Set.of(),
                Set.of(),
                Set.of(),
                11);

        List<Long> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().map(Vorschlag::buchId).toList();

        // Das hier kontrollierte Buch sollte bei ausreichenden Büchern gesperrt sein
        assertTrue(vorschlaege.contains(HOBBIT_ID));
    }

    @Test
    void liefertHoechstensZehnKartenProEmpfehlungsrunde() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine),
                new Verlauf(List.of(), List.of()),
                Set.of(),
                Set.of(),
                Set.of(),
                1);

        List<Vorschlag> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter);

        assertEquals(10, vorschlaege.size());
    }

    @Test
    void liefertLeereRundeWennAlleAusgeschlossen() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine),
                new Verlauf(List.of(), List.of()),
                Set.of(),
                Set.of(),
                Set.of(HOBBIT_ID, ES_ID, HUNGER_GAMES_ID, HARRY_POTTER_ID, WENN_SIE_WUESSTE_ID, FRIEDHOF_DER_KUSCHELTIERE_ID,
                        SHINING_ID, CARRIE_ID, REVIVAL_ID, CUJO_ID, CHRISTINE_ID),
                1);

        List<Vorschlag> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter);

        assertEquals(0, vorschlaege.size());
    }

    @Test
    void passendesBekanntesBuchSchlaegtUnpassendesNeues() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(harryPotter, es, friedhofDerKuscheltiere, shining, carrie, revival),
                new Verlauf(List.of(new VerlaufEintrag(HARRY_POTTER_ID, 1),
                        new VerlaufEintrag(FRIEDHOF_DER_KUSCHELTIERE_ID, 2),
                        new VerlaufEintrag(SHINING_ID, 3),
                        new VerlaufEintrag(CARRIE_ID, 4),
                        new VerlaufEintrag(REVIVAL_ID, 5)),
                        List.of(new FeedbackEintrag(FRIEDHOF_DER_KUSCHELTIERE_ID, Feedback.DISLIKE, 2),
                                new FeedbackEintrag(SHINING_ID, Feedback.DISLIKE, 3),
                                new FeedbackEintrag(CARRIE_ID, Feedback.DISLIKE, 4),
                                new FeedbackEintrag(REVIVAL_ID, Feedback.DISLIKE, 5))),
                Set.of(FANTASY),
                Set.of(),
                Set.of(),
                30);

        List<Long> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().map(Vorschlag::buchId).toList();

        // Harry Potter wurde übersprungen, passt aber zum Lieblingsgenre. Andere Bücher sind neu aber durch Dislikes schlechter gewichtet.
        assertEquals(List.of(HARRY_POTTER_ID, ES_ID), vorschlaege);
    }

    @Test
    void entdeckungsplatzNurFuerNeueBuecher() {
        parameter.put(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE, 2.0);
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(harryPotter, es, friedhofDerKuscheltiere, shining, carrie, revival, wennSieWuesste, cujo, christine),
                new Verlauf(List.of(new VerlaufEintrag(HARRY_POTTER_ID, 1),
                        new VerlaufEintrag(FRIEDHOF_DER_KUSCHELTIERE_ID, 2),
                        new VerlaufEintrag(SHINING_ID, 3),
                        new VerlaufEintrag(CARRIE_ID, 4),
                        new VerlaufEintrag(REVIVAL_ID, 5),
                        new VerlaufEintrag(WENN_SIE_WUESSTE_ID, 6)),
                        List.of(new FeedbackEintrag(FRIEDHOF_DER_KUSCHELTIERE_ID, Feedback.DISLIKE, 2),
                                new FeedbackEintrag(SHINING_ID, Feedback.DISLIKE, 3),
                                new FeedbackEintrag(CARRIE_ID, Feedback.DISLIKE, 4),
                                new FeedbackEintrag(REVIVAL_ID, Feedback.DISLIKE, 5))),
                Set.of(),
                Set.of(),
                Set.of(),
                30);

        List<Vorschlag> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().filter(Vorschlag::istExploration).toList();

        // Alle Bücher sind durch Empfehlungen oder Bewertungen ihrer Genres und Autoren bekannt
        assertEquals(0, vorschlaege.size());
    }

    @Test
    void fuelltNurFehlendeKartenMitAeltestemGesperrtenBuchAuf() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, hungerGames, wennSieWuesste, friedhofDerKuscheltiere, shining, carrie,
                        revival, cujo, christine,   // 9 neue, nicht gesperrte Bücher
                        es, harryPotter),           // 2 gesperrte Bücher
                new Verlauf(List.of(
                        new VerlaufEintrag(ES_ID, 12),            // Älter gesperrt
                        new VerlaufEintrag(HARRY_POTTER_ID, 18)), // Jünger gesperrt
                        List.of()),
                Set.of(FANTASY),
                Set.of(),
                Set.of(),
                30);

        List<Long> vorschlaegeIds = getVorschlaegeIds(algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter));

        assertEquals(10, vorschlaegeIds.size());
        assertTrue(vorschlaegeIds.contains(ES_ID));
        assertFalse(vorschlaegeIds.contains(HARRY_POTTER_ID));
    }

    @Test
    void begrenztBuecherDesselbenAutorsProRunde() {
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(es, shining, carrie, revival, cujo, christine, friedhofDerKuscheltiere,   // 7 Bücher von Stephen King
                        hobbit, hungerGames, wennSieWuesste, harryPotter),
                new Verlauf(List.of(), List.of()),
                Set.of(HORROR),    // Bücher von Stephen King sollten am besten passen
                Set.of(),
                Set.of(),
                1);

        List<Long> vorschlaegeIds = getVorschlaegeIds(algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter));
        Set<Long> kingBuecher = Set.of(ES_ID, SHINING_ID, CARRIE_ID, REVIVAL_ID, CUJO_ID, CHRISTINE_ID, FRIEDHOF_DER_KUSCHELTIERE_ID);

        int kingInDenErstenSechs = (int) vorschlaegeIds.subList(0, 6).stream().filter(kingBuecher::contains).count();
        // Ohne Grenzen wären mehr Bücher des Autoren Stephen King vorhanden
        assertEquals(2, kingInDenErstenSechs);
    }

    @Test
    void begrenztBuecherDesselbenGenresProRunde() {
        parameter.put(EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_GENRE, 1.0);
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(es, shining, carrie, wennSieWuesste),
                new Verlauf(List.of(), List.of()),
                Set.of(HORROR),
                Set.of(),
                Set.of(),
                1);

        List<Vorschlag> vorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter);

        // Ohne Grenze stünden alle Horror-Bücher vorne
        assertEquals(WENN_SIE_WUESSTE_ID, vorschlaege.get(1).buchId());
    }

    @Test
    void entdeckungsplaetzeBevorzugenVerschiedeneAutoren() {
        parameter.put(EmpfehlungsparameterDefinition.ENTDECKUNGSPLAETZE, 5.0);
        parameter.put(EmpfehlungsparameterDefinition.MAX_BUECHER_PRO_AUTOR, 1.0);
        AlgorithmusInput input = new AlgorithmusInput(
                List.of(harryPotter, hobbit, hungerGames, es, shining, wennSieWuesste),
                new Verlauf(List.of(), List.of()),
                Set.of(FANTASY),
                Set.of(),
                Set.of(),
                1);

        List<Long> entdeckungsIds = algorithmus.generiereNaechsteEmpfehlungsrunde(input, parameter)
                .stream().filter(Vorschlag::istExploration).map(Vorschlag::buchId).toList();

        // Nach ES wird statt Shining zuerst McFadden entdeckt, da King die Grenze bereits erreicht hat.
        // Shining kommt trotzdem auf den letzten Entdeckungsplatz, weil kein anderer unbekannter Kandidat übrig ist
        assertEquals(List.of(ES_ID, WENN_SIE_WUESSTE_ID, SHINING_ID), entdeckungsIds);
    }
}