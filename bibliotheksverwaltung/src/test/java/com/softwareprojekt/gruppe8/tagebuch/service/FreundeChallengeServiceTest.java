package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallenge;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.FreundeTeilnahmeStatus;
import com.softwareprojekt.gruppe8.tagebuch.repository.FreundeChallengeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.FreundeChallengeTeilnahmeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testet private Lesechallenges, Einladungen und den persönlichen Lesefortschritt.
 *
 * @author Daniil Ovetckii
 */
class FreundeChallengeServiceTest {

    private static final Long BENUTZER_ID = 1L;
    private static final Long FREUND_ID = 2L;
    private static final Long FREMDER_ID = 3L;
    private static final Long CHALLENGE_ID = 100L;
    private final LocalDate heute = LocalDate.now();

    private final FreundeChallengeRepository challenges = mock(FreundeChallengeRepository.class);
    private final FreundeChallengeTeilnahmeRepository teilnahmen = mock(FreundeChallengeTeilnahmeRepository.class);
    private final FreundschaftService freundschaften = mock(FreundschaftService.class);
    private final BuchRepository buecher = mock(BuchRepository.class);
    private final UserRepository benutzerRepository = mock(UserRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final FreundeChallengeService service = new FreundeChallengeService(challenges, teilnahmen,
            freundschaften, buecher, benutzerRepository, authenticatedUser);

    private final User benutzer = mock(User.class);
    private final User freund = mock(User.class);

    @BeforeEach
    void vorbereiten() {
        when(benutzer.getId()).thenReturn(BENUTZER_ID);
        when(freund.getId()).thenReturn(FREUND_ID);
        when(authenticatedUser.get()).thenReturn(Optional.of(benutzer));

        Freundschaft freundschaft = new Freundschaft();
        freundschaft.setNutzer1(benutzer);
        freundschaft.setNutzer2(freund);
        when(freundschaften.findeFreunde(benutzer)).thenReturn(List.of(freundschaft));

        when(challenges.save(any(FreundeChallenge.class))).thenAnswer(aufruf -> aufruf.getArgument(0));
    }

    private void erstelleSeitenChallenge(Set<Long> einladungen) {
        service.erstellen(BENUTZER_ID, "Gemeinsam lesen", "", FreundeChallengeTyp.SEITEN,
                null, 100, heute, heute.plusDays(7), einladungen);
    }

    // Legt eine offene Challenge und den eigenen Teilnahmedatensatz für Statusänderungen an.
    private FreundeChallengeTeilnahme eigeneTeilnahme(Long erstellerId, boolean istErsteller) {
        FreundeChallenge challenge = new FreundeChallenge(erstellerId, "Gemeinsam lesen", "",
                FreundeChallengeTyp.SEITEN, null, null, 100, heute, heute.plusDays(7));
        FreundeChallengeTeilnahme teilnahme = new FreundeChallengeTeilnahme(challenge, BENUTZER_ID, istErsteller, heute);
        when(challenges.findeGesperrt(CHALLENGE_ID, BENUTZER_ID)).thenReturn(Optional.of(challenge));
        when(teilnahmen.findByChallenge_IdAndBenutzerId(CHALLENGE_ID, BENUTZER_ID)).thenReturn(Optional.of(teilnahme));
        return teilnahme;
    }

    @Test
    void challengeWirdMitErstellerUndEinladungGespeichert() {
        List<FreundeChallengeTeilnahme> gespeichert = new ArrayList<>();
        when(teilnahmen.saveAll(anyList())).thenAnswer(aufruf -> {
            Iterable<FreundeChallengeTeilnahme> eintraege = aufruf.getArgument(0);
            eintraege.forEach(gespeichert::add);
            return gespeichert;
        });

        erstelleSeitenChallenge(Set.of(FREUND_ID));

        assertEquals(2, gespeichert.size());
        FreundeChallengeTeilnahme eigenerEintrag = gespeichert.get(0);
        FreundeChallengeTeilnahme einladung = gespeichert.get(1);
        assertEquals(BENUTZER_ID, eigenerEintrag.getBenutzerId());
        assertEquals(FreundeTeilnahmeStatus.ANGENOMMEN, eigenerEintrag.getStatus());
        assertEquals(FREUND_ID, einladung.getBenutzerId());
        assertEquals(FreundeTeilnahmeStatus.EINGELADEN, einladung.getStatus());
        assertSame(eigenerEintrag.getChallenge(), einladung.getChallenge());
        assertEquals(100, eigenerEintrag.getChallenge().getZielwert());
        verify(challenges).save(eigenerEintrag.getChallenge());
    }

    @Test
    void buchChallengeVerwendetAusgewaehltesBuchUndZielEins() {
        Buch buch = new Buch();
        buch.setId(500L);
        buch.setTitel("Das Testbuch");
        when(buecher.findById(500L)).thenReturn(Optional.of(buch));
        List<FreundeChallengeTeilnahme> gespeichert = new ArrayList<>();
        when(teilnahmen.saveAll(anyList())).thenAnswer(aufruf -> {
            Iterable<FreundeChallengeTeilnahme> eintraege = aufruf.getArgument(0);
            eintraege.forEach(gespeichert::add);
            return gespeichert;
        });

        service.erstellen(BENUTZER_ID, "Ein Buch lesen", "", FreundeChallengeTyp.BUCH,
                500L, null, heute, heute.plusDays(7), Set.of(FREUND_ID));

        FreundeChallenge challenge = gespeichert.get(0).getChallenge();
        assertEquals(FreundeChallengeTyp.BUCH, challenge.getTyp());
        assertEquals(500L, challenge.getBuchId());
        assertEquals("Das Testbuch", challenge.getBuchTitel());
        assertEquals(1, challenge.getZielwert());
    }

    @Test
    void fremdePersonDarfNichtEingeladenWerden() {
        assertThrows(AccessDeniedException.class, () -> erstelleSeitenChallenge(Set.of(FREMDER_ID)));
        verify(challenges, never()).save(any(FreundeChallenge.class));
        verify(teilnahmen, never()).saveAll(anyList());
    }

    @Test
    void ohneEinladungKannKeineFreundeChallengeErstelltWerden() {
        assertThrows(IllegalArgumentException.class, () -> erstelleSeitenChallenge(Set.of()));
        verify(challenges, never()).save(any(FreundeChallenge.class));
    }

    @Test
    void maximalFuenfOffeneChallengesProErsteller() {
        when(challenges.countByErstellerIdAndBeendetFalseAndEnddatumGreaterThanEqual(BENUTZER_ID, heute))
                .thenReturn(5L);

        assertThrows(IllegalStateException.class, () -> erstelleSeitenChallenge(Set.of(FREUND_ID)));
        verify(challenges, never()).save(any(FreundeChallenge.class));
    }

    @Test
    void startdatumInDerVergangenheitWirdAbgelehnt() {
        assertThrows(IllegalArgumentException.class, () -> service.erstellen(BENUTZER_ID, "Lesen", "",
                FreundeChallengeTyp.SEITEN, null, 100, heute.minusDays(1), heute, Set.of(FREUND_ID)));
        verify(challenges, never()).save(any(FreundeChallenge.class));
    }

    @Test
    void zielwertNullWirdAbgelehnt() {
        assertThrows(IllegalArgumentException.class, () -> service.erstellen(BENUTZER_ID, "Lesen", "",
                FreundeChallengeTyp.SEITEN, null, 0, heute, heute.plusDays(1), Set.of(FREUND_ID)));
        verify(challenges, never()).save(any(FreundeChallenge.class));
    }

    @Test
    void offeneEinladungKannAngenommenWerden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);

        service.antworten(BENUTZER_ID, CHALLENGE_ID, true);

        assertEquals(FreundeTeilnahmeStatus.ANGENOMMEN, teilnahme.getStatus());
        assertEquals(heute, teilnahme.getBeigetretenAm());
    }

    @Test
    void offeneEinladungKannAbgelehntWerden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);

        service.antworten(BENUTZER_ID, CHALLENGE_ID, false);

        assertEquals(FreundeTeilnahmeStatus.ABGELEHNT, teilnahme.getStatus());
        assertNull(teilnahme.getBeigetretenAm());
    }

    @Test
    void nachEndeKannEinladungNichtMehrAngenommenWerden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);
        teilnahme.getChallenge().beenden(heute);

        assertThrows(IllegalStateException.class, () -> service.antworten(BENUTZER_ID, CHALLENGE_ID, true));
        assertEquals(FreundeTeilnahmeStatus.EINGELADEN, teilnahme.getStatus());
    }

    @Test
    void ohneBestaetigteFreundschaftKannEinladungNichtAngenommenWerden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);
        when(freundschaften.findeFreunde(benutzer)).thenReturn(List.of());

        assertThrows(AccessDeniedException.class, () -> service.antworten(BENUTZER_ID, CHALLENGE_ID, true));
        assertEquals(FreundeTeilnahmeStatus.EINGELADEN, teilnahme.getStatus());
    }

    @Test
    void teilnehmerKannAustreten() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);
        teilnahme.antworten(true, heute);

        service.austreten(BENUTZER_ID, CHALLENGE_ID);
        assertEquals(FreundeTeilnahmeStatus.AUSGETRETEN, teilnahme.getStatus());
    }

    @Test
    void nurErstellerDarfChallengeBeenden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(FREUND_ID, false);
        teilnahme.antworten(true, heute);

        assertThrows(AccessDeniedException.class, () -> service.beenden(BENUTZER_ID, CHALLENGE_ID));
        assertFalse(teilnahme.getChallenge().isBeendet());
    }

    @Test
    void erstellerKannChallengeBeenden() {
        FreundeChallengeTeilnahme teilnahme = eigeneTeilnahme(BENUTZER_ID, true);

        service.beenden(BENUTZER_ID, CHALLENGE_ID);
        assertTrue(teilnahme.getChallenge().isBeendet());
        assertEquals(heute, teilnahme.getChallenge().getBeendetAm());
    }

    @Test
    void eingeladenerBenutzerDarfFortschrittNochNichtSehen() {
        eigeneTeilnahme(FREUND_ID, false);

        assertThrows(AccessDeniedException.class, () -> service.findeFortschritt(BENUTZER_ID, CHALLENGE_ID));
        verify(teilnahmen, never()).findByChallenge_IdAndStatus(anyLong(), any(FreundeTeilnahmeStatus.class));
    }

    @Test
    void fremdeBenutzerIdWirdAbgelehnt() {
        assertThrows(AccessDeniedException.class, () -> service.findeFortschritt(FREMDER_ID, CHALLENGE_ID));
        verifyNoInteractions(teilnahmen);
    }

    @Test
    void fortschrittWirdFuerJedenTeilnehmerSeitBeitrittBerechnet() {
        LocalDate start = heute.minusDays(3);
        FreundeChallenge challenge = new FreundeChallenge(BENUTZER_ID, "Lesen", "",
                FreundeChallengeTyp.SEITEN, null, null, 100, start, heute.plusDays(1));
        FreundeChallengeTeilnahme eigen = new FreundeChallengeTeilnahme(challenge, BENUTZER_ID, true, start);
        FreundeChallengeTeilnahme anderer = new FreundeChallengeTeilnahme(challenge, FREUND_ID, false, start);
        anderer.antworten(true, heute.minusDays(1));
        List<Long> ids = List.of(BENUTZER_ID, FREUND_ID);

        when(teilnahmen.findByChallenge_IdAndBenutzerId(CHALLENGE_ID, BENUTZER_ID)).thenReturn(Optional.of(eigen));
        when(teilnahmen.findByChallenge_IdAndStatus(CHALLENGE_ID, FreundeTeilnahmeStatus.ANGENOMMEN))
                .thenReturn(List.of(eigen, anderer));
        when(benutzerRepository.findAllById(ids)).thenReturn(List.of(benutzer, freund));
        when(teilnahmen.findeSeitensummen(ids, start, heute, null)).thenReturn(List.of(
                new Object[]{BENUTZER_ID, start, 25L},
                new Object[]{FREUND_ID, start, 90L}, // Vor der Annahme der Einladung gelesen.
                new Object[]{FREUND_ID, heute.minusDays(1), 50L},
                new Object[]{FREUND_ID, heute, 50L}));

        List<FreundeChallengeService.Fortschritt> fortschritte = service.findeFortschritt(BENUTZER_ID, CHALLENGE_ID);

        assertEquals(2, fortschritte.size());
        assertEquals(25, fortschritte.get(0).prozent());
        assertEquals(25L, fortschritte.get(0).wert());
        assertFalse(fortschritte.get(0).zielErreicht());
        assertEquals(100, fortschritte.get(1).prozent());
        assertEquals(100L, fortschritte.get(1).wert());
        assertTrue(fortschritte.get(1).zielErreicht());
    }

    @Test
    void buchFortschrittErreichtOhneBuchabschlussHoechstensNeunundneunzigProzent() {
        assertEquals(50, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.BUCH, 0, 100, 1, 200, false));
        assertEquals(99, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.BUCH, 0, 200, 1, 200, false));
        assertEquals(100, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.BUCH, 1, 200, 1, 200, true));
    }

    @Test
    void seitenUndBuecherFortschrittWerdenBerechnet() {
        assertEquals(50, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.SEITEN, 50, 50, 100, null, false));
        assertEquals(25, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.BUECHER, 1, 0, 4, null, false));
        assertEquals(0, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.BUCH, 0, 100, 1, null, false));
        assertEquals(0, FreundeChallengeService.berechneProzent(
                FreundeChallengeTyp.SEITEN, 10, 10, 0, null, false));
    }

    @Test
    void teilnahmezeitraumSchliesstStartUndEnddatumEin() {
        LocalDate start = heute.minusDays(3);
        assertTrue(FreundeChallengeService.liegtImZeitraum(start, start, heute));
        assertTrue(FreundeChallengeService.liegtImZeitraum(heute, start, heute));
        assertFalse(FreundeChallengeService.liegtImZeitraum(start.minusDays(1), start, heute));
        assertFalse(FreundeChallengeService.liegtImZeitraum(heute.plusDays(1), start, heute));
        assertFalse(FreundeChallengeService.liegtImZeitraum(null, start, heute));
    }
}
