package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testet die Zuordnung abgeschlossener Bücher zum Zeitraum
 * und die Vermeidung von Duplikaten.
 *
 * @author Daniil Ovetckii
 */
class LeseabschlussServiceTest {

    private static final Long BENUTZER_ID = 1L;

    private final LocalDate start =
            LocalDate.of(2026, 12, 1);

    private final LocalDate heute =
            LocalDate.of(2026, 12, 8);

    private final TagebucheintragRepository repository =
            mock(TagebucheintragRepository.class);

    private final LeseabschlussService service =
            new LeseabschlussService(repository);

    // Erzeugt eine vom Repository gelieferte Abschlusszeile.
    private Buchabschluss.Projektion projektion(
            Long buchId,
            LocalDate bibliotheksdatum,
            long seiten,
            LocalDate letzterLesetag) {

        Buchabschluss.Projektion zeile =
                mock(Buchabschluss.Projektion.class);

        when(zeile.getBuchId()).thenReturn(buchId);
        when(zeile.getTitel()).thenReturn("Testbuch " + buchId);
        when(zeile.getBibliotheksdatum()).thenReturn(bibliotheksdatum);
        when(zeile.getBuchseiten()).thenReturn(200);
        when(zeile.getDokumentierteSeiten()).thenReturn(seiten);
        when(zeile.getLetzterLesetag()).thenReturn(letzterLesetag);

        return zeile;
    }

    // Hinterlegt die bereits vorbereiteten Abschlussdaten.
    private void vorbereiteAbschlussdaten(
            Buchabschluss.Projektion... zeilen) {

        when(repository.findeGeleseneBuecherImZeitraum(
                BENUTZER_ID,
                Lesestatus.GELESEN,
                start,
                heute,
                heute
        )).thenReturn(List.of(zeilen));
    }

    @Test
    void korrigiertesAbschlussdatumWirdZurueckgegeben() {

        vorbereiteAbschlussdaten(
                projektion(100L, heute, 200,
                        heute.minusDays(2))
        );

        List<Buchabschluss> abschluesse =
                service.findeAbschluesse(
                        BENUTZER_ID, start, heute, heute);

        assertEquals(1, abschluesse.size());
        assertEquals(
                heute.minusDays(2),
                abschluesse.get(0).datum()
        );
    }

    @Test
    void doppeltesBuchWirdNurEinmalMitFruehestemDatumGezaehlt() {

        vorbereiteAbschlussdaten(
                projektion(100L, heute, 200, start),
                projektion(100L, heute, 200,
                        heute.minusDays(1))
        );

        List<Buchabschluss> abschluesse =
                service.findeAbschluesse(
                        BENUTZER_ID, start, heute, heute);

        // Doppelte Bücher werden nur einmal mit dem
        // frühesten Abschlussdatum berücksichtigt.
        assertEquals(1, abschluesse.size());
        assertEquals(start, abschluesse.get(0).datum());
    }

    @Test
    void zweiUnterschiedlicheBuecherAmSelbenTagBleibenErhalten() {

        vorbereiteAbschlussdaten(
                projektion(100L, heute, 200, heute),
                projektion(101L, heute, 200, heute)
        );

        assertEquals(
                2,
                service.findeAbschluesse(
                        BENUTZER_ID, start, heute, heute
                ).size()
        );
    }

    @Test
    void abgeschlossenesBuchAusserhalbDesZeitraumsWirdNichtGezaehlt() {

        vorbereiteAbschlussdaten(
                projektion(100L, heute, 200,
                        start.minusDays(1))
        );

        assertTrue(
                service.findeAbschluesse(
                        BENUTZER_ID, start, heute, heute
                ).isEmpty()
        );
    }

    @Test
    void enddatumWirdAufHeuteBegrenzt() {

        vorbereiteAbschlussdaten(
                projektion(
                        100L,
                        heute.plusDays(1),
                        200,
                        heute.plusDays(1)
                )
        );

        assertTrue(
                service.findeAbschluesse(
                        BENUTZER_ID,
                        start,
                        heute.plusDays(5),
                        heute
                ).isEmpty()
        );

        verify(repository).findeGeleseneBuecherImZeitraum(
                BENUTZER_ID,
                Lesestatus.GELESEN,
                start,
                heute,
                heute
        );
    }

    @Test
    void zukuenftigerZeitraumLoestKeineAbfrageAus() {

        assertTrue(
                service.findeAbschluesse(
                        BENUTZER_ID,
                        heute.plusDays(1),
                        heute.plusDays(5),
                        heute
                ).isEmpty()
        );

        verifyNoInteractions(repository);
    }
}
