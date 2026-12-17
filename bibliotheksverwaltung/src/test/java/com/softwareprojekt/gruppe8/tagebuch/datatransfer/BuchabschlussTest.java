package com.softwareprojekt.gruppe8.tagebuch.datatransfer;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Testet die Ermittlung des tatsächlichen Abschlussdatums eines Buches.
 *
 * @author Daniil Ovetckii
 */
class BuchabschlussTest {

    private final LocalDate bibliotheksdatum = LocalDate.of(2026, 12, 8);
    private final LocalDate letzterLesetag = LocalDate.of(2026, 12, 6);

    @Test
    void vollstaendigDokumentiertesBuchVerwendetLetztenLesetag() {
        assertEquals(letzterLesetag,
                Buchabschluss.bestimmeDatum(bibliotheksdatum, 200, 200, letzterLesetag));
    }

    @Test
    void teilweiseDokumentiertesBuchBehaeltBibliotheksdatum() {
        assertEquals(bibliotheksdatum,
                Buchabschluss.bestimmeDatum(bibliotheksdatum, 200, 150, letzterLesetag));
    }

    @Test
    void unbekannteBuchlaengeBehaeltBibliotheksdatum() {
        assertEquals(bibliotheksdatum,
                Buchabschluss.bestimmeDatum(bibliotheksdatum, null, 200, letzterLesetag));
        assertEquals(bibliotheksdatum,
                Buchabschluss.bestimmeDatum(bibliotheksdatum, 0, 0, letzterLesetag));
    }

    @Test
    void fehlenderLesetagBehaeltBibliotheksdatum() {
        assertEquals(bibliotheksdatum,
                Buchabschluss.bestimmeDatum(bibliotheksdatum, 200, 200, null));
    }

    @Test
    void recordLiefertKorrigiertesAbschlussdatum() {
        Buchabschluss abschluss = new Buchabschluss(100L, "Testbuch", "123", bibliotheksdatum,
                200, 200L, letzterLesetag);

        assertEquals(letzterLesetag, abschluss.datum());
        assertEquals(100L, abschluss.buchId());
    }
}
