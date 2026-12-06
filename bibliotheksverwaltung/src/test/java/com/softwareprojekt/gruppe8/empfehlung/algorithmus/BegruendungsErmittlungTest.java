package com.softwareprojekt.gruppe8.empfehlung.algorithmus;


import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class BegruendungsErmittlungTest {
    //Genre Testdaten
    private static final Long FANTASY = 1L;
    private static final Long WISSENSCHAFT = 2L;

    //Autor Testdaten
    private static final Long JK_ROWLING = 10L;
    private static final Long TOLKIEN = 11L;
    private static final Long HAWKING = 12L;

    //Buecher Testdaten
    private static final Long HARRY_POTTER_ID = 100L;
    private static final Long HARRY_POTTER_2_ID = 101L;
    private static final Long HOBBIT_ID = 102L;
    private static final Long WISSENSCHAFTSBUCH_ID = 103L;
    private static final Long BUCH_OHNE_AUTOR_ID = 104L;
    private static final Long LEERES_BUCH_ID = 105L;

    private final BuchInfo harryPotter = new BuchInfo(HARRY_POTTER_ID, "Harry Potter",
            Map.of(FANTASY, "Fantasy"), Map.of(JK_ROWLING, "J.K. Rowling"));
    private final BuchInfo harryPotter2 = new BuchInfo(HARRY_POTTER_2_ID, "Harry Potter und die Kammer des Schreckens",
            Map.of(FANTASY, "Fantasy"), Map.of(JK_ROWLING, "J.K. Rowling"));
    private final BuchInfo hobbit = new BuchInfo(HOBBIT_ID, "Der Hobbit",
            Map.of(FANTASY, "Fantasy"), Map.of(TOLKIEN, "Tolkien"));
    private final BuchInfo wissenschaftsBuch = new BuchInfo(WISSENSCHAFTSBUCH_ID, "Wissenschaft",
            Map.of(WISSENSCHAFT, "Wissenschaft"), Map.of(HAWKING, "Hawking"));
    private final BuchInfo buchOhneAutor = new BuchInfo(BUCH_OHNE_AUTOR_ID, "Buch ohne Autor",
            Map.of(FANTASY, "Fantasy"), Map.of());
    private final BuchInfo leeresBuch = new BuchInfo(LEERES_BUCH_ID, "Leeres Buch",
            Map.of(), Map.of());

    private Map<EmpfehlungsparameterDefinition, Double> standardparameter() {
        Map<EmpfehlungsparameterDefinition, Double> parameter = new HashMap<>();
        for (EmpfehlungsparameterDefinition definition : EmpfehlungsparameterDefinition.values()) {
            parameter.put(definition, definition.getStandardwert());
        }
        return parameter;
    }

    private Begruendung ermittle(BuchInfo buch, Kandidatenklasse klasse, boolean istExploration,
                                 List<BuchInfo> weitereBuecher, List<VerlaufEintrag> verlauf,
                                 Set<Long> lieblingsgenres, Set<Long> gefolgteAutoren) {
        List<BuchInfo> alleBuecher = new ArrayList<>(weitereBuecher);
        alleBuecher.add(buch);
        AlgorithmusInput input = new AlgorithmusInput(alleBuecher, new Verlauf(verlauf),
                lieblingsgenres, gefolgteAutoren, Set.of(), 100);
        Map<EmpfehlungsparameterDefinition, Double> parameter = standardparameter();
        Interessenprofil profil = new Interessenprofil(input, parameter);
        BegruendungsErmittlung ermittlung = new BegruendungsErmittlung(profil, input,
                parameter.get(EmpfehlungsparameterDefinition.ANTEIL_AUTOR));
        return ermittlung.bestimme(new Kandidat(buch, klasse, 0.0), istExploration);
    }

    @Test
    void entdeckungsplatzWirdAlsEntdeckungBegruendet() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                true,
                List.of(),
                List.of(),
                Set.of(FANTASY),
                Set.of());

        assertEquals(Begruendungsart.ENTDECKUNG, begruendung.art());
    }

    @Test
    void geliktesBuchWirdAlsBereitsGemochtBegruendet() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.GELIKED,
                false,
                List.of(),
                List.of(),
                Set.of(FANTASY),
                Set.of());

        assertEquals(Begruendungsart.BEREITS_GEMOCHT, begruendung.art());
    }

    @Test
    void gefolgterAutorWirdGenannt() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(),
                List.of(),
                Set.of(FANTASY),
                Set.of(JK_ROWLING));

        assertEquals(Begruendungsart.GEFOLGTER_AUTOR, begruendung.art());
        assertEquals("J.K. Rowling", begruendung.bezug());
    }

    @Test
    void gemochterAutorWirdGenannt() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(harryPotter2),
                List.of(new VerlaufEintrag(HARRY_POTTER_2_ID, 1, Feedback.LIKE)),
                Set.of(),
                Set.of());

        assertEquals(Begruendungsart.GEMOCHTER_AUTOR, begruendung.art());
        assertEquals("J.K. Rowling", begruendung.bezug());
    }

    @Test
    void gemochterAutorSchlaegtLieblingsgenre() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(harryPotter2),
                List.of(new VerlaufEintrag(HARRY_POTTER_2_ID, 1, Feedback.LIKE)),
                Set.of(FANTASY),
                Set.of());

        assertEquals(Begruendungsart.GEMOCHTER_AUTOR, begruendung.art());
        assertEquals("J.K. Rowling", begruendung.bezug());
    }

    @Test
    void nichtBewerteterAutorWirdNichtGenannt() {
        Begruendung begruendung = ermittle(
                wissenschaftsBuch,
                Kandidatenklasse.NEU,
                false,
                List.of(),
                List.of(),
                Set.of(WISSENSCHAFT),
                Set.of());

        assertEquals(Begruendungsart.LIEBLINGSGENRE, begruendung.art());
        assertEquals("Wissenschaft", begruendung.bezug());
    }

    @Test
    void gemochtesGenreWirdGenannt() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(hobbit),
                List.of(new VerlaufEintrag(HOBBIT_ID, 1, Feedback.LIKE)),
                Set.of(),
                Set.of());

        assertEquals(Begruendungsart.GEMOCHTES_GENRE, begruendung.art());
        assertEquals("Fantasy", begruendung.bezug());
    }

    @Test
    void mitLeeremProfilAllgemeineBegruendung() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(),
                List.of(),
                Set.of(),
                Set.of());

        assertEquals(Begruendungsart.ALLGEMEIN, begruendung.art());
    }

    @Test
    void abgelehntesGenreErgibtAllgemeineBegruendung() {
        Begruendung begruendung = ermittle(
                harryPotter,
                Kandidatenklasse.NEU,
                false,
                List.of(hobbit),
                List.of(new VerlaufEintrag(HOBBIT_ID, 1, Feedback.DISLIKE)),
                Set.of(),
                Set.of());

        assertEquals(Begruendungsart.ALLGEMEIN, begruendung.art());
    }

    @Test
    void buchOhneAutorNenntGenre() {
        Begruendung begruendung = ermittle(
                buchOhneAutor,
                Kandidatenklasse.NEU,
                false,
                List.of(),
                List.of(),
                Set.of(FANTASY),
                Set.of());

        assertEquals(Begruendungsart.LIEBLINGSGENRE, begruendung.art());
        assertEquals("Fantasy", begruendung.bezug());
    }

    @Test
    void buchOhneGenreUndAutorErgibtAllgemein() {
        Begruendung begruendung = ermittle(
                leeresBuch,
                Kandidatenklasse.NEU,
                false,
                List.of(),
                List.of(),
                Set.of(),
                Set.of());

        assertEquals(Begruendungsart.ALLGEMEIN, begruendung.art());
    }
}