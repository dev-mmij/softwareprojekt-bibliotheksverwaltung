package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.LeseserieBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testet Punkte, Abzeichen und die Auswertung der persönlichen Leseserie.
 *
 * @author Daniil Ovetckii
 */
class BelohnungServiceTest {

    private static final Long BENUTZER_ID = 1L;
    private final LocalDate heute = LocalDate.now();

    private final ChallengeBelohnungRepository belohnungRepository = mock(ChallengeBelohnungRepository.class);
    private final LeseserieBelohnungRepository serieRepository = mock(LeseserieBelohnungRepository.class);
    private final TagebucheintragRepository tagebuchRepository = mock(TagebucheintragRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final BelohnungService service = new BelohnungService(belohnungRepository, serieRepository,
            tagebuchRepository, authenticatedUser);

    @BeforeEach
    void vorbereiten() {
        User benutzer = mock(User.class);
        when(benutzer.getId()).thenReturn(BENUTZER_ID);
        when(authenticatedUser.get()).thenReturn(Optional.of(benutzer));
        when(serieRepository.findeErhalteneStufen(BENUTZER_ID)).thenReturn(List.of());
    }

    private ChallengeBelohnung belohnung(Integer punkte, String abzeichen, LocalDate datum) {
        Lesechallenge challenge = new Lesechallenge("Testchallenge", "",
                ChallengeTyp.TAEGLICHE_CHALLENGE, datum, datum, 20, punkte, abzeichen);
        return new ChallengeBelohnung(BENUTZER_ID, challenge, punkte, abzeichen, datum);
    }

    @Test
    void punkteAllerChallengeBelohnungenWerdenSummiert() {
        when(belohnungRepository.findByBenutzerId(BENUTZER_ID)).thenReturn(List.of(
                belohnung(50, "Leseroutine", heute), belohnung(100, null, heute),
                belohnung(null, "", heute)));

        assertEquals(150, service.berechneGesamtpunkte(BENUTZER_ID));
    }

    @Test
    void reinePunktebelohnungZaehltNichtAlsAbzeichen() {
        when(belohnungRepository.findByBenutzerId(BENUTZER_ID)).thenReturn(List.of(
                belohnung(50, "Leseroutine", heute), belohnung(100, null, heute),
                belohnung(20, " ", heute)));

        assertEquals(1L, service.zaehleAbzeichen(BENUTZER_ID));
    }

    @Test
    void belohnungenWerdenNachZeitraumGefiltert() {
        LocalDate dezember = LocalDate.of(2026, 12, 6);
        ChallengeBelohnung erste = belohnung(50, "Leseroutine", dezember);
        ChallengeBelohnung zweite = belohnung(70, "Leseroutine", dezember.plusDays(1));
        ChallengeBelohnung dritte = belohnung(100, "Monatsheld", dezember.minusMonths(1));
        List<ChallengeBelohnung> alle = List.of(erste, zweite, dritte);

        assertEquals(List.of(erste, zweite), service.filtereBelohnungen(alle, 2026, YearMonth.from(dezember), null));
        assertEquals(List.of(erste), service.filtereBelohnungen(alle, 2026, YearMonth.from(dezember), dezember));
    }

    @Test
    void ohneBelohnungenSindPunkteUndAbzeichenNull() {
        when(belohnungRepository.findByBenutzerId(BENUTZER_ID)).thenReturn(List.of());

        assertEquals(0, service.berechneGesamtpunkte(BENUTZER_ID));
        assertEquals(0L, service.zaehleAbzeichen(BENUTZER_ID));
    }

    @Test
    void seitenAbzeichenBleibtUnterGrenzwertGesperrt() {
        when(tagebuchRepository.summiereGeleseneSeiten(BENUTZER_ID, heute)).thenReturn(4L);

        BelohnungService.SeitenAbzeichen abzeichen = service.berechneSeitenAbzeichen(BENUTZER_ID);
        assertEquals(0L, abzeichen.anzahlFreigeschaltet());
        assertEquals("Federling", abzeichen.naechsteStufe().name());
        assertFalse(abzeichen.istFreigeschaltet(abzeichen.naechsteStufe()));
    }

    @Test
    void seitenAbzeichenWirdGenauAmGrenzwertFreigeschaltet() {
        when(tagebuchRepository.summiereGeleseneSeiten(BENUTZER_ID, heute)).thenReturn(5L);

        BelohnungService.SeitenAbzeichen abzeichen = service.berechneSeitenAbzeichen(BENUTZER_ID);
        assertEquals(5L, abzeichen.geleseneSeiten());
        assertEquals(1L, abzeichen.anzahlFreigeschaltet());
        assertTrue(abzeichen.istFreigeschaltet(abzeichen.stufen().get(0)));
        assertEquals(10, abzeichen.naechsteStufe().seiten());
        assertEquals("Spurensucher", abzeichen.naechsteStufe().name());
    }

    @Test
    void nachLetzterSeitenstufeGibtEsKeineNaechsteStufe() {
        when(tagebuchRepository.summiereGeleseneSeiten(BENUTZER_ID, heute)).thenReturn(10000L);

        BelohnungService.SeitenAbzeichen abzeichen = service.berechneSeitenAbzeichen(BENUTZER_ID);
        assertEquals(14L, abzeichen.anzahlFreigeschaltet());
        assertNull(abzeichen.naechsteStufe());
    }

    @Test
    void zusammenhaengendeLesetageBildenEineSerie() {
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute))
                .thenReturn(List.of(heute, heute.minusDays(2), heute.minusDays(1), heute.minusDays(1)));

        BelohnungService.Leseserie serie = service.berechneLeseserie(BENUTZER_ID);
        assertEquals(3, serie.aktuell());
        assertEquals(3, serie.laengste());
        // Doppelte Einträge am selben Tag verlängern die Serie nicht.
        assertEquals(3, serie.lesetage().size());
    }

    @Test
    void serieBisGesternBleibtHeuteAktiv() {
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute))
                .thenReturn(List.of(heute.minusDays(2), heute.minusDays(1)));

        assertEquals(2, service.berechneLeseserie(BENUTZER_ID).aktuell());
    }

    @Test
    void lesepauseVerkuerztAktuelleAberNichtLaengsteSerie() {
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute))
                .thenReturn(List.of(heute.minusDays(5), heute.minusDays(4), heute.minusDays(3), heute));

        BelohnungService.Leseserie serie = service.berechneLeseserie(BENUTZER_ID);
        assertEquals(1, serie.aktuell());
        assertEquals(3, serie.laengste());
    }

    @Test
    void serieOhneLesetageBeginntBeiNull() {
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute)).thenReturn(List.of());

        BelohnungService.Leseserie serie = service.berechneLeseserie(BENUTZER_ID);
        assertEquals(0, serie.aktuell());
        assertEquals(0, serie.laengste());
        assertEquals(3, serie.naechste().tage());
    }

    @Test
    void ersteSerienbelohnungWirdBeiDreiTagenVergeben() {
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute))
                .thenReturn(List.of(heute.minusDays(2), heute.minusDays(1), heute));

        service.pruefeLeseserie(BENUTZER_ID);

        verify(serieRepository).vergebe(BENUTZER_ID, 3, 30, "Funkenhüter", heute);
        verify(serieRepository, never()).vergebe(eq(BENUTZER_ID), eq(5), anyInt(), anyString(), any(LocalDate.class));
    }

    @Test
    void bereitsErhalteneSerienbelohnungWirdNichtErneutVergeben() {
        when(serieRepository.findeErhalteneStufen(BENUTZER_ID)).thenReturn(List.of(3));
        when(tagebuchRepository.findeLesetage(BENUTZER_ID, heute))
                .thenReturn(List.of(heute.minusDays(2), heute.minusDays(1), heute));

        service.pruefeLeseserie(BENUTZER_ID);

        verify(serieRepository, never()).vergebe(anyLong(), anyInt(), anyInt(), anyString(), any(LocalDate.class));
        assertEquals(5, service.berechneLeseserie(BENUTZER_ID).naechste().tage());
    }

    @Test
    void fremdeBelohnungenSindNichtZugaenglich() {
        assertThrows(AccessDeniedException.class, () -> service.berechneGesamtpunkte(2L));
        verifyNoInteractions(belohnungRepository);
    }

    @Test
    void zusammengefuehrteAnzeigenZaehlenPunkteUndAbzeichenKorrekt() {
        List<BelohnungService.BelohnungsAnzeige> anzeigen = List.of(
                new BelohnungService.BelohnungsAnzeige("Funkenhüter", 30, heute, true, 3),
                new BelohnungService.BelohnungsAnzeige("Leseroutine", 50, heute, false, 0),
                new BelohnungService.BelohnungsAnzeige(null, 10, heute, false, 0));

        assertEquals(90L, service.summiereAnzeigen(anzeigen));
        assertEquals(2L, service.zaehleAnzeigen(anzeigen));
        assertEquals("Punktebelohnung", anzeigen.get(2).anzeigename());
    }
}
