package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit-Tests fuer das Interessenprofil zur Berechnung der Gewichte aus Genres und Autoren sowie vorherigen
 * Empfehlungen
 *
 * @author Niklas Prell
 */
class InteressenprofilTest {
    //Toleranz
    private static final double TOLERANZ = 0.000000001;

    //Autorentestdaten
    private static final Long JK_ROWLING = 10L, KING = 11L, COLLINS = 12L, TOLKIEN = 13L, MCFADDEN = 14L, STRAUB = 15L;

    //Buechertestdaten
    private static final Long ES_ID = 100L, HOBBIT_ID = 101L, HUNGER_GAMES_ID = 102L, HARRY_POTTER_ID = 104L, WENN_SIE_WUESSTE_ID = 105L,
            LEERES_BUCH_ID = 106L, TALISMAN_ID = 107L;

    //Genretestdaten
    private static final Long FANTASY = 1L, KRIMI = 2L, ABENTEUER = 3L, HORROR = 4L, THRILLER = 5L, DYSTOPIE = 6L;

    //BuchInfos
    private BuchInfo hobbit;
    private BuchInfo es;
    private BuchInfo hungerGames;
    private BuchInfo harryPotter;
    private BuchInfo wennSieWuesste;
    private BuchInfo leeresBuch;
    private BuchInfo talisman;

    //Interessenprofil
    private Interessenprofil profil;
    private Interessenprofil nachObenBegrenztesProfil;
    private Interessenprofil nachUntenBegrenztesProfil;

    //Parameterwerte
    private Map<EmpfehlungsparameterDefinition, Double> parameterWerte;

    @BeforeEach
    void setUp() {
        //Daten vorbereiten
        hobbit = new BuchInfo(HOBBIT_ID, "Der Hobbit", Map.of(FANTASY, "Fantasy", ABENTEUER, "Abenteuer"),
                Map.of(TOLKIEN, "Tolkien"));
        es = new BuchInfo(ES_ID, "ES", Map.of(HORROR, "Horror"), Map.of(KING, "King"));
        hungerGames = new BuchInfo(HUNGER_GAMES_ID, "Die Tribute von Panem", Map.of(FANTASY, "Fantasy", DYSTOPIE, "Dystopie"),
                Map.of(COLLINS, "Collins"));
        harryPotter = new BuchInfo(HARRY_POTTER_ID, "Harry Potter", Map.of(FANTASY, "Fantasy"), Map.of(JK_ROWLING, "J.K Rowling"));
        wennSieWuesste = new BuchInfo(WENN_SIE_WUESSTE_ID, "Wenn Sie wuesste", Map.of(THRILLER, "Thriller"), Map.of(MCFADDEN, "McFadden"));
        leeresBuch = new BuchInfo(LEERES_BUCH_ID, "", Map.of(), Map.of());
        talisman = new BuchInfo(TALISMAN_ID, "Der Talisman", Map.of(FANTASY, "Fantasy", HORROR, "Horror"),
                Map.of(KING, "King", STRAUB, "Straub"));

        //Vorherige Bewertungen
        List<VerlaufEintrag> verlaufEintraege = List.of(
                new VerlaufEintrag(HOBBIT_ID, 1, Feedback.LIKE),
                new VerlaufEintrag(ES_ID, 2, Feedback.DISLIKE));
        Verlauf verlauf = new Verlauf(verlaufEintraege);

        AlgorithmusInput input = new AlgorithmusInput(
                List.of(hobbit, es, hungerGames, harryPotter), verlauf, Set.of(FANTASY, DYSTOPIE),
                Set.of(COLLINS, TOLKIEN), Set.of(), 3);

        parameterWerte = new HashMap<>(Map.of(
                EmpfehlungsparameterDefinition.STARTWERT_LIEBLINGSGENRE, 0.5,
                EmpfehlungsparameterDefinition.BONUS_GEFOLGTER_AUTOR, 0.5,
                EmpfehlungsparameterDefinition.DAUMEN_HOCH_GENRE, 0.2,
                EmpfehlungsparameterDefinition.DAUMEN_RUNTER_GENRE, 0.2,
                EmpfehlungsparameterDefinition.DAUMEN_HOCH_AUTOR, 0.2,
                EmpfehlungsparameterDefinition.DAUMEN_RUNTER_AUTOR, 0.2,
                EmpfehlungsparameterDefinition.GEWICHT_MAX, 1.0,
                EmpfehlungsparameterDefinition.GEWICHT_MIN, -1.0,
                EmpfehlungsparameterDefinition.HALBWERTSZEIT_BEWERTUNG, Double.POSITIVE_INFINITY)); //Ignorieren der Halbswertszeit

        //Interessenprofil bilden
        profil = new Interessenprofil(input, parameterWerte);

        //Begrenzte Interessenprofile bilden
        parameterWerte.put(EmpfehlungsparameterDefinition.GEWICHT_MAX, 0.5);
        nachObenBegrenztesProfil = new Interessenprofil(input, parameterWerte);
        parameterWerte.put(EmpfehlungsparameterDefinition.GEWICHT_MIN, -0.1);
        parameterWerte.put(EmpfehlungsparameterDefinition.GEWICHT_MAX, 1.0);
        nachUntenBegrenztesProfil = new Interessenprofil(input, parameterWerte);
    }

    @Test
    void berechnetGewichteAusLieblingsgenresFeedbackUndGefolgtenAutoren() {
        assertEquals(0.7, profil.getGenreGewicht(FANTASY), TOLERANZ);
        assertEquals(0.2, profil.getGenreGewicht(ABENTEUER), TOLERANZ);
        assertEquals(-0.2, profil.getGenreGewicht(HORROR), TOLERANZ);
        assertEquals(0.5, profil.getGenreGewicht(DYSTOPIE), TOLERANZ);
        assertEquals(0.0, profil.getGenreGewicht(KRIMI), TOLERANZ);
        assertEquals(0.0, profil.getGenreGewicht(THRILLER), TOLERANZ);
        assertEquals(-0.2, profil.getAutorGewicht(KING), TOLERANZ);
        assertEquals(0.5, profil.getAutorGewicht(COLLINS), TOLERANZ);
        assertEquals(0.7, profil.getAutorGewicht(TOLKIEN), TOLERANZ);
        assertEquals(0.0, profil.getAutorGewicht(JK_ROWLING), TOLERANZ);
    }

    @Test
    void erkenntBuchMitNurUnbekanntenGenresUndAutoren() {
        assertTrue(profil.istUnbekannt(wennSieWuesste));
        assertFalse(profil.istUnbekannt(hobbit));
    }

    @Test
    void berechnetGenreDurchschnittBeiBuchMitMehrerenBewertungen() {
        assertEquals(0.45, profil.getGenreDurchschnitt(hobbit), TOLERANZ);
    }

    @Test
    void berechnetAutorDuchschnittBeiBuchMitMehrerenAutoren() {
        assertEquals(-0.1, profil.getAutorDurchschnitt(talisman), TOLERANZ);
    }

    @Test
    void liefertDurchschnittVonNullBeiBuchMitKeinerBewertung() {
        assertEquals(0.0, profil.getGenreDurchschnitt(wennSieWuesste), TOLERANZ);
        assertEquals(0.0, profil.getAutorDurchschnitt(wennSieWuesste), TOLERANZ);
    }

    @Test
    void liefertDurchschnittVonNullBeiBuchOhneGenreUndOhneAutor() {
        assertEquals(0.0, profil.getGenreDurchschnitt(leeresBuch), TOLERANZ);
        assertEquals(0.0, profil.getAutorDurchschnitt(leeresBuch), TOLERANZ);
    }

    @Test
    void speichertObereGewichtGrenzeFuerGenreOderAutorWennDieGrenzeUeberschrittenWird() {
        assertEquals(0.5, nachObenBegrenztesProfil.getGenreGewicht(FANTASY), TOLERANZ);
        assertEquals(0.5, nachObenBegrenztesProfil.getAutorGewicht(TOLKIEN), TOLERANZ);
    }

    @Test
    void speichertNormalesGewichtAuchBeiStaerkererBegrenzung() {
        assertEquals(0.2, nachObenBegrenztesProfil.getGenreGewicht(ABENTEUER), TOLERANZ);
        assertEquals(0.5, nachObenBegrenztesProfil.getAutorGewicht(COLLINS), TOLERANZ);
    }

    @Test
    void speichertUntereGewichtGrenzeFuerGenreOderAutorWennDieGrenzeUnterschrittenWird() {
        assertEquals(-0.1, nachUntenBegrenztesProfil.getGenreGewicht(HORROR), TOLERANZ);
        assertEquals(-0.1, nachUntenBegrenztesProfil.getAutorGewicht(KING), TOLERANZ);
    }

    @Test
    void aeltereBewertungZaehltWenigerAlsNeue() {
        Verlauf verlauf = new Verlauf(List.of(new VerlaufEintrag(ES_ID, 2, Feedback.DISLIKE)));
        AlgorithmusInput kurzDanachInput = new AlgorithmusInput(
                List.of(es),
                verlauf,
                Set.of(),
                Set.of(),
                Set.of(),
                3);

        AlgorithmusInput vielSpaeterInput = new AlgorithmusInput(
                List.of(es),
                verlauf,
                Set.of(),
                Set.of(),
                Set.of(),
                102);

        Map<EmpfehlungsparameterDefinition, Double> mitVerfall = new HashMap<>(parameterWerte);
        mitVerfall.put(EmpfehlungsparameterDefinition.HALBWERTSZEIT_BEWERTUNG, 20.0);

        Interessenprofil neu = new Interessenprofil(kurzDanachInput, mitVerfall);
        Interessenprofil alt = new Interessenprofil(vielSpaeterInput, mitVerfall);

        assertTrue(alt.getGenreGewicht(HORROR) > neu.getGenreGewicht(HORROR));
    }
}