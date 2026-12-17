package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testet das Speichern von Tagebucheinträgen, den Buchfortschritt und die Zugriffskontrolle.
 *
 * @author Daniil Ovetckii
 */
class TagebuchServiceTest {

    private static final Long BENUTZER_ID = 1L;
    private static final Long FREMDER_BENUTZER_ID = 2L;
    private static final Long BUCH_ID = 100L;
    private static final Long EINTRAG_ID = 200L;
    private static final Long BIBLIOTHEK_ID = 300L;

    private final TagebucheintragRepository repository = mock(TagebucheintragRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final BibliothekService bibliothekService = mock(BibliothekService.class);
    private final ChallengeService challengeService = mock(ChallengeService.class);
    private final BelohnungService belohnungService = mock(BelohnungService.class);
    private final LeseabschlussService leseabschlussService = mock(LeseabschlussService.class);
    private final TagebuchService service = new TagebuchService(repository, authenticatedUser,
            bibliothekService, challengeService, belohnungService, leseabschlussService);

    private final User benutzer = mock(User.class);
    private final Buch buch = new Buch();
    private final Bibliothekseintrag bibliothekseintrag = new Bibliothekseintrag();
    private final LocalDate heute = LocalDate.now();

    // Bereitet einen angemeldeten Benutzer und ein Buch mit 200 Seiten vor.
    @BeforeEach
    void vorbereiten() {
        when(benutzer.getId()).thenReturn(BENUTZER_ID);
        when(authenticatedUser.get()).thenReturn(Optional.of(benutzer));

        buch.setId(BUCH_ID);
        buch.setTitel("Das Testbuch");
        buch.setSeitenzahl(200);
        buch.setAutoren(Set.of());

        ReflectionTestUtils.setField(bibliothekseintrag, "id", BIBLIOTHEK_ID);
        bibliothekseintrag.setBenutzer(benutzer);
        bibliothekseintrag.setBuch(buch);
        bibliothekseintrag.setLesestatus(Lesestatus.LESE_ICH_GERADE);
        when(repository.findeEigenenBibliothekseintrag(BENUTZER_ID, BUCH_ID))
                .thenReturn(Optional.of(bibliothekseintrag));

        // Das Repository gibt den gespeicherten Eintrag zurück, ohne eine Datenbank zu benötigen.
        when(repository.saveAndFlush(any(Tagebucheintrag.class)))
                .thenAnswer(aufruf -> aufruf.getArgument(0));
    }

    @Test
    void gueltigerEintragWirdGespeichert() {
        Tagebucheintrag eintrag = service.erstelleEintrag(BENUTZER_ID, buch, heute, " Spannend! ", 30);

        assertEquals(BENUTZER_ID, eintrag.getBenutzerId());
        assertSame(buch, eintrag.getBuch());
        assertEquals(heute, eintrag.getDatum());
        assertEquals(30, eintrag.getGeleseneSeiten());
        assertEquals("Spannend!", eintrag.getNotiz());
        verify(repository).saveAndFlush(eintrag);
        verify(challengeService).pruefeAbschluesse(BENUTZER_ID);
        verify(belohnungService).pruefeLeseserie(BENUTZER_ID);
    }

    @Test
    void negativeSeitenWerdenAbgelehnt() {
        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "Notiz", -1));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void fehlendeSeitenzahlWirdAbgelehnt() {
        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "Notiz", null));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void buchlaengeDarfNichtUeberschrittenWerden() {
        when(repository.summiereBuchseiten(BENUTZER_ID, BUCH_ID)).thenReturn(190L);

        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "", 11));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void genauDieVerbleibendenSeitenWerdenAkzeptiert() {
        when(repository.summiereBuchseiten(BENUTZER_ID, BUCH_ID)).thenReturn(190L);

        Tagebucheintrag eintrag = service.erstelleEintrag(BENUTZER_ID, buch, heute, "", 10);
        assertEquals(10, eintrag.getGeleseneSeiten());
        verify(repository).saveAndFlush(eintrag);
    }

    @Test
    void zukuenftigesLesedatumWirdAbgelehnt() {
        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute.plusDays(1), "", 10));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void reineNotizZuGelesenemBuchWirdOhneLesefortschrittGespeichert() {
        bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);
        bibliothekseintrag.setBeendetAm(heute.minusDays(5));

        Tagebucheintrag eintrag = service.erstelleEintrag(BENUTZER_ID, buch, heute, "Mein Fazit", 0);

        assertEquals(0, eintrag.getGeleseneSeiten());
        assertEquals("Mein Fazit", eintrag.getNotiz());
        assertEquals(heute.minusDays(5), bibliothekseintrag.getBeendetAm());
        verify(repository).saveAndFlush(eintrag);
        verify(repository, never()).summiereBuchseiten(anyLong(), anyLong());
        // Reine Notizen dürfen keine neuen Challenge- oder Serienbelohnungen auslösen.
        verifyNoInteractions(challengeService, belohnungService);
    }

    @Test
    void neueLeseseitenZuGelesenemBuchWerdenAbgelehnt() {
        bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);

        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "Notiz", 1));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
        verifyNoInteractions(challengeService, belohnungService);
    }

    @Test
    void leereNotizOhneSeitenWirdAbgelehnt() {
        bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);

        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "   ", 0));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void zuLangeNotizWirdAbgelehnt() {
        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "a".repeat(2001), 1));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void laufendeLektuereErfordertPositiveSeitenzahl() {
        assertThrows(IllegalArgumentException.class,
                () -> service.erstelleEintrag(BENUTZER_ID, buch, heute, "Notiz", 0));
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void bearbeitenZaehltAlteSeitenNichtDoppelt() {
        Tagebucheintrag eintrag = new Tagebucheintrag(BENUTZER_ID, buch, heute, "Alt", 30);
        when(repository.findById(EINTRAG_ID)).thenReturn(Optional.of(eintrag));
        when(repository.summiereBuchseiten(BENUTZER_ID, BUCH_ID)).thenReturn(180L);

        // 180 - 30 + 50 = 200 Seiten; die Buchlänge wird nicht überschritten.
        Tagebucheintrag gespeichert = service.aktualisiereEintrag(EINTRAG_ID, BENUTZER_ID,
                buch, heute, "Korrigiert", 50);

        assertSame(eintrag, gespeichert);
        assertEquals(50, gespeichert.getGeleseneSeiten());
        verify(repository).saveAndFlush(eintrag);
        verify(challengeService).pruefeAbschluesse(BENUTZER_ID);
    }

    @Test
    void seitenEinesAbgeschlossenenBuchesDuerfenNichtGeaendertWerden() {
        bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);
        Tagebucheintrag eintrag = new Tagebucheintrag(BENUTZER_ID, buch, heute, "Alt", 30);
        when(repository.findById(EINTRAG_ID)).thenReturn(Optional.of(eintrag));

        assertThrows(IllegalArgumentException.class, () -> service.aktualisiereEintrag(
                EINTRAG_ID, BENUTZER_ID, buch, heute, "Neu", 31));
        assertEquals(30, eintrag.getGeleseneSeiten());
        verify(repository, never()).saveAndFlush(any(Tagebucheintrag.class));
    }

    @Test
    void bearbeitenReinerNotizStartetKeineAbschlusspruefung() {
        bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);
        Tagebucheintrag eintrag = new Tagebucheintrag(BENUTZER_ID, buch, heute.minusDays(1), "Alt", 0);
        when(repository.findById(EINTRAG_ID)).thenReturn(Optional.of(eintrag));

        service.aktualisiereEintrag(EINTRAG_ID, BENUTZER_ID, buch, heute, "Neu", 0);

        assertEquals("Neu", eintrag.getNotiz());
        assertEquals(0, eintrag.getGeleseneSeiten());
        verifyNoInteractions(challengeService, belohnungService);
    }

    @Test
    void eigenerEintragWirdGeloescht() {
        Tagebucheintrag eintrag = new Tagebucheintrag(BENUTZER_ID, buch, heute, "", 30);
        when(repository.findById(EINTRAG_ID)).thenReturn(Optional.of(eintrag));

        service.loescheEintrag(EINTRAG_ID, BENUTZER_ID);
        verify(repository).delete(eintrag);
    }

    @Test
    void fremderEintragDarfNichtGeloeschtWerden() {
        Tagebucheintrag eintrag = new Tagebucheintrag(FREMDER_BENUTZER_ID, buch, heute, "", 30);
        when(repository.findById(EINTRAG_ID)).thenReturn(Optional.of(eintrag));

        assertThrows(AccessDeniedException.class, () -> service.loescheEintrag(EINTRAG_ID, BENUTZER_ID));
        verify(repository, never()).delete(any(Tagebucheintrag.class));
    }

    @Test
    void fremdesTagebuchDarfNichtGelesenWerden() {
        assertThrows(AccessDeniedException.class, () -> service.findeEintraege(FREMDER_BENUTZER_ID));
        verify(repository, never()).findByBenutzerIdOrderByDatumDesc(anyLong());
    }

    @Test
    void ohneAnmeldungIstKeinZugriffMoeglich() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> service.findeEintraege(BENUTZER_ID));
        verify(repository, never()).findByBenutzerIdOrderByDatumDesc(anyLong());
    }

    @Test
    void unvollstaendigesBuchKannNichtAbgeschlossenWerden() {
        when(repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(BENUTZER_ID, BUCH_ID))
                .thenReturn(List.of(new Tagebucheintrag(BENUTZER_ID, buch, heute, "", 199)));

        assertThrows(IllegalStateException.class, () -> service.markiereBuchAlsGelesen(BENUTZER_ID, BUCH_ID));
        verifyNoInteractions(bibliothekService, challengeService);
    }

    @Test
    void buchabschlussVerwendetLetztenPositivenLesetag() {
        LocalDate lesetag = heute.minusDays(4);
        when(repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(BENUTZER_ID, BUCH_ID))
                .thenReturn(List.of(
                        new Tagebucheintrag(BENUTZER_ID, buch, heute, "Fazit", 0),
                        new Tagebucheintrag(BENUTZER_ID, buch, lesetag, "", 200)));
        when(bibliothekService.lesestatusAendern(benutzer, BIBLIOTHEK_ID, Lesestatus.GELESEN))
                .thenAnswer(aufruf -> {
                    bibliothekseintrag.setLesestatus(Lesestatus.GELESEN);
                    bibliothekseintrag.setBeendetAm(heute);
                    return bibliothekseintrag;
                });
        doAnswer(aufruf -> {
            Runnable aenderung = aufruf.getArgument(1);
            aenderung.run();
            return null;
        }).when(challengeService).mitZurueckgestellterAbschlusspruefung(eq(BENUTZER_ID), any(Runnable.class));
        doAnswer(aufruf -> {
            // Der Fortschritt wird erst nach der Korrektur des Abschlussdatums geprüft.
            assertEquals(lesetag, bibliothekseintrag.getBeendetAm());
            return 0;
        }).when(challengeService).pruefeAbschluesse(BENUTZER_ID);

        service.markiereBuchAlsGelesen(BENUTZER_ID, BUCH_ID);

        assertEquals(Lesestatus.GELESEN, bibliothekseintrag.getLesestatus());
        assertEquals(lesetag, bibliothekseintrag.getBeendetAm());
        verify(repository).flush();
        verify(challengeService).pruefeAbschluesse(BENUTZER_ID);
    }

    @Test
    void lesefortschrittWirdBerechnetUndAufHundertBegrenzt() {
        assertEquals(0.0, service.berechneLesefortschritt(0, 200), 0.001);
        assertEquals(25.0, service.berechneLesefortschritt(50, 200), 0.001);
        assertEquals(100.0, service.berechneLesefortschritt(200, 200), 0.001);
        assertEquals(100.0, service.berechneLesefortschritt(250, 200), 0.001);
        assertEquals(0.0, service.berechneLesefortschritt(50, null), 0.001);
        assertEquals(0.0, service.berechneLesefortschritt(50, 0), 0.001);
    }

    @Test
    void restseitenWerdenNichtNegativ() {
        assertEquals(150, service.berechneRestseiten(50, 200));
        assertEquals(0, service.berechneRestseiten(250, 200));
        assertTrue(service.istVollstaendigGelesen(200, 200));
        assertFalse(service.istVollstaendigGelesen(199, 200));
        assertFalse(service.istVollstaendigGelesen(0, null));
    }

    @Test
    void tagessummenWerdenNachDatumZugeordnet() {
        LocalDate gestern = heute.minusDays(1);
        when(repository.findeTagessummen(BENUTZER_ID, gestern, heute))
                .thenReturn(List.of(new Object[]{gestern, 20L}, new Object[]{heute, 30L}));

        assertEquals(Map.of(gestern, 20, heute, 30), service.findeTagessummen(BENUTZER_ID, gestern, heute));
    }

    @Test
    void kalenderBegrenztZeitraumAufHeute() {
        LocalDate start = heute.minusDays(2);
        when(repository.findeKalenderBuchseiten(BENUTZER_ID, start, heute))
                .thenReturn(List.<Object[]>of(new Object[]{heute, BUCH_ID, "Das Testbuch", null, 25L}));

        List<TagebuchService.KalenderBuch> buecher = service.findeKalenderBuecher(
                BENUTZER_ID, start, heute.plusDays(2));

        assertEquals(1, buecher.size());
        assertEquals(heute, buecher.get(0).datum());
        assertEquals(BUCH_ID, buecher.get(0).buchId());
        assertEquals(25L, buecher.get(0).seiten());
        verify(repository).findeKalenderBuchseiten(BENUTZER_ID, start, heute);
    }

    @Test
    void zukuenftigerKalenderzeitraumLoestKeineAbfrageAus() {
        assertTrue(service.findeKalenderBuecher(BENUTZER_ID, heute.plusDays(1), heute.plusDays(2)).isEmpty());
        verify(repository, never()).findeKalenderBuchseiten(anyLong(), any(LocalDate.class), any(LocalDate.class));
    }

    @Test
    void archivVerwendetAchtBuecherProSeiteUndGetrimmtenSuchtext() {
        PageRequest anfrage = PageRequest.of(0, 8);
        Page<Object[]> ergebnis = new PageImpl<>(List.<Object[]>of(
                new Object[]{BUCH_ID, "Das Testbuch", null, 200, heute, heute.minusDays(3)}), anfrage, 1);
        when(repository.findeGefilterteArchivseite(BENUTZER_ID, Lesestatus.GELESEN, "Testbuch", "titel", anfrage))
                .thenReturn(ergebnis);
        when(repository.findeArchivEintragszahlen(BENUTZER_ID, List.of(BUCH_ID)))
                .thenReturn(List.<Object[]>of(new Object[]{BUCH_ID, 3L, 2L}));
        when(repository.findeArchivAutoren(BENUTZER_ID, List.of(BUCH_ID)))
                .thenReturn(List.<Object[]>of(new Object[]{BUCH_ID, "Testautor"}));

        TagebuchService.ArchivSeite archiv = service.ladeArchivseite(BENUTZER_ID, 0, " Testbuch ", "titel");

        assertEquals(1L, archiv.gesamt());
        assertEquals(1, archiv.seitenanzahl());
        assertEquals(1, archiv.buecher().size());
        assertEquals("Testautor", archiv.buecher().get(0).autoren());
        assertEquals(3L, archiv.buecher().get(0).eintraege());
        assertEquals(2L, archiv.buecher().get(0).notizen());
        verify(repository).findeGefilterteArchivseite(BENUTZER_ID, Lesestatus.GELESEN, "Testbuch", "titel", anfrage);
    }

    @Test
    void archivSpringtNachLoeschungAufLetzteVorhandeneSeite() {
        PageRequest alteSeite = PageRequest.of(2, 8);
        PageRequest letzteSeite = PageRequest.of(0, 8);
        Page<Object[]> ergebnis = new PageImpl<>(List.<Object[]>of(
                new Object[]{BUCH_ID, "Das Testbuch", null, 200, heute, heute.minusDays(3)}), letzteSeite, 1);
        when(repository.findeGefilterteArchivseite(BENUTZER_ID, Lesestatus.GELESEN, "", "neu", alteSeite))
                .thenReturn(Page.empty(alteSeite));
        when(repository.findeGefilterteArchivseite(BENUTZER_ID, Lesestatus.GELESEN, "", "neu", letzteSeite))
                .thenReturn(ergebnis);

        TagebuchService.ArchivSeite archiv = service.ladeArchivseite(BENUTZER_ID, 2);
        assertEquals(0, archiv.seite());
        assertEquals(1, archiv.seitenanzahl());
        assertEquals(1, archiv.buecher().size());
    }
}
