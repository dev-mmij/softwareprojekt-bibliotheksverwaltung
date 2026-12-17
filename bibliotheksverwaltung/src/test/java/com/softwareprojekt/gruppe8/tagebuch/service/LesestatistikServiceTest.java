package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.Mockito.*;

/**
 * Testet die persönliche Monats- und Jahresstatistik der gelesenen Bücher und Seiten.
 *
 * @author Daniil Ovetckii
 */
class LesestatistikServiceTest {

    private static final Long BENUTZER_ID = 1L;
    private final LocalDate heute = LocalDate.now();
    private final LocalDate monatsbeginn = heute.withDayOfMonth(1);

    private final BibliothekService bibliothekService = mock(BibliothekService.class);
    private final TagebuchService tagebuchService = mock(TagebuchService.class);
    private final BelohnungService belohnungService = mock(BelohnungService.class);
    private final LeseabschlussService leseabschlussService = mock(LeseabschlussService.class);
    private final LesestatistikService service = new LesestatistikService(bibliothekService, tagebuchService,
            belohnungService, leseabschlussService);
    private final User benutzer = mock(User.class);
    private final BelohnungService.Leseserie leereSerie = new BelohnungService.Leseserie(0, 0, Set.of(), null);

    @BeforeEach
    void vorbereiten() {
        when(benutzer.getId()).thenReturn(BENUTZER_ID);
        when(bibliothekService.getBibliothek(benutzer)).thenReturn(List.of());
        when(tagebuchService.findeTagessummen(BENUTZER_ID, monatsbeginn, heute)).thenReturn(Map.of());
        when(leseabschlussService.findeAbschluesse(BENUTZER_ID, heute.withDayOfYear(1), heute, heute))
                .thenReturn(List.of());
        when(belohnungService.berechneLeseserie(BENUTZER_ID)).thenReturn(leereSerie);
    }

    // Erstellt einen vollständig gelesenen Buchtitel für die Jahresstatistik.
    private Buchabschluss abschluss(Long id, LocalDate datum) {
        return new Buchabschluss(id, "Testbuch " + id, "123", datum, 200, 200L, datum);
    }

    private Bibliothekseintrag bibliothekseintrag(Lesestatus status) {
        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        eintrag.setLesestatus(status);
        return eintrag;
    }

    @Test
    void ohneLeseaktivitaetSindAlleKennzahlenNull() {
        LesestatistikService.Lesestatistik statistik = service.berechneStatistik(benutzer);

        assertEquals(heute.getYear(), statistik.jahr());
        assertEquals(0, statistik.gelesenImJahr());
        assertEquals(0, statistik.gelesenImMonat());
        assertEquals(0, statistik.seitenImMonat());
        assertEquals(0.0, statistik.seitenProKalendertag(), 0.001);
        assertArrayEquals(new int[12], statistik.buecherProMonat());
        assertSame(leereSerie, statistik.leseserie());
    }

    @Test
    void geleseneBuecherWerdenMonatsUndJahresstatistikZugeordnet() {
        // Im Januar sind Monats- und Jahresstatistik für die bisherigen Abschlüsse identisch.
        LocalDate andererMonat = heute.getMonth() == Month.JANUARY ? heute : heute.withDayOfYear(1);
        when(leseabschlussService.findeAbschluesse(BENUTZER_ID, heute.withDayOfYear(1), heute, heute))
                .thenReturn(List.of(abschluss(100L, heute), abschluss(101L, andererMonat)));

        LesestatistikService.Lesestatistik statistik = service.berechneStatistik(benutzer);

        assertEquals(2, statistik.gelesenImJahr());
        assertEquals(heute.getMonth() == Month.JANUARY ? 2 : 1, statistik.gelesenImMonat());
        int[] erwartet = new int[12];
        erwartet[heute.getMonthValue() - 1]++;
        erwartet[andererMonat.getMonthValue() - 1]++;
        assertArrayEquals(erwartet, statistik.buecherProMonat());
    }

    @Test
    void geplanteUndAktuellGeleseneBuecherWerdenGetrenntGezaehlt() {
        when(bibliothekService.getBibliothek(benutzer)).thenReturn(List.of(
                bibliothekseintrag(Lesestatus.MOECHTE_ICH_LESEN),
                bibliothekseintrag(Lesestatus.MOECHTE_ICH_LESEN),
                bibliothekseintrag(Lesestatus.LESE_ICH_GERADE),
                bibliothekseintrag(Lesestatus.ABGEBROCHEN),
                bibliothekseintrag(Lesestatus.GELESEN)));

        LesestatistikService.Lesestatistik statistik = service.berechneStatistik(benutzer);
        assertEquals(2, statistik.geplant());
        assertEquals(1, statistik.aktuell());
    }

    @Test
    void monatlicheSeitenUndTagesdurchschnittWerdenBerechnet() {
        int seiten = heute.getDayOfMonth() * 20;
        when(tagebuchService.findeTagessummen(BENUTZER_ID, monatsbeginn, heute))
                .thenReturn(Map.of(heute, seiten));

        LesestatistikService.Lesestatistik statistik = service.berechneStatistik(benutzer);
        assertEquals(seiten, statistik.seitenImMonat());
        assertEquals(20.0, statistik.seitenProKalendertag(), 0.001);
        verify(tagebuchService).findeTagessummen(BENUTZER_ID, monatsbeginn, heute);
    }

    @Test
    void vergangenerMonatVerwendetAlleKalendertage() {
        // Im Januar gibt es im aktuellen Jahr noch keinen vergangenen Monat.
        assumeTrue(heute.getMonth() != Month.JANUARY);
        YearMonth monat = YearMonth.from(heute).minusMonths(1);
        int seiten = monat.lengthOfMonth() * 10;
        when(tagebuchService.findeTagessummen(BENUTZER_ID, monat.atDay(1), monat.atEndOfMonth()))
                .thenReturn(Map.of(monat.atDay(1), seiten));
        when(leseabschlussService.findeAbschluesse(BENUTZER_ID, heute.withDayOfYear(1), heute, heute))
                .thenReturn(List.of(abschluss(100L, monat.atEndOfMonth()), abschluss(101L, heute)));

        LesestatistikService.Lesestatistik statistik = service.berechneStatistik(benutzer, monat.getMonth());

        assertEquals(2, statistik.gelesenImJahr());
        assertEquals(1, statistik.gelesenImMonat());
        assertEquals(seiten, statistik.seitenImMonat());
        assertEquals(10.0, statistik.seitenProKalendertag(), 0.001);
        verify(tagebuchService).findeTagessummen(BENUTZER_ID, monat.atDay(1), monat.atEndOfMonth());
    }

    @Test
    void zukuenftigerMonatWirdAbgelehnt() {
        // Im Dezember existiert kein zukünftiger Monat innerhalb des laufenden Jahres.
        assumeTrue(heute.getMonth() != Month.DECEMBER);

        assertThrows(IllegalArgumentException.class,
                () -> service.berechneStatistik(benutzer, Month.of(heute.getMonthValue() + 1)));
        verifyNoInteractions(bibliothekService, leseabschlussService);
    }

    @Test
    void ohneBenutzerKannKeineStatistikBerechnetWerden() {
        assertThrows(IllegalArgumentException.class, () -> service.berechneStatistik(null));
        verifyNoInteractions(bibliothekService, leseabschlussService);
    }

    @Test
    void unberechtigterZugriffStopptBerechnungVorDatenabfrage() {
        doThrow(new AccessDeniedException("Kein Zugriff")).when(tagebuchService).pruefeZugriff(BENUTZER_ID);

        assertThrows(AccessDeniedException.class, () -> service.berechneStatistik(benutzer));
        verifyNoInteractions(bibliothekService, leseabschlussService, belohnungService);
    }

    @Test
    void monatswerteDesRecordsKoennenNichtVonAussenGeaendertWerden() {
        int[] monatswerte = new int[12];
        monatswerte[0] = 2;
        LesestatistikService.Lesestatistik statistik = new LesestatistikService.Lesestatistik(
                heute.getYear(), 2, 2, 0, 0, 200, 10, monatswerte, leereSerie);

        monatswerte[0] = 100;
        int[] kopie = statistik.buecherProMonat();
        kopie[0] = 200;

        assertEquals(2, statistik.buecherProMonat()[0]);
    }
}
