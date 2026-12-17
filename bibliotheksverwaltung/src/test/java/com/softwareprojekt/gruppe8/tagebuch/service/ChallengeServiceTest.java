package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.ChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.TaeglicheChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeTeilnahmeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.LesechallengeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testet offizielle Lesechallenges, Teilnehmerstatus, Berechtigungen und Belohnungen.
 *
 * @author Daniil Ovetckii
 */
class ChallengeServiceTest {

    private static final Long BENUTZER_ID = 1L;
    private static final Long CHALLENGE_ID = 100L;
    private final LocalDate heute = LocalDate.now();

    private final LesechallengeRepository challengeRepository = mock(LesechallengeRepository.class);
    private final ChallengeTeilnahmeRepository teilnahmeRepository = mock(ChallengeTeilnahmeRepository.class);
    private final BibliothekseintragRepository bibliothekRepository = mock(BibliothekseintragRepository.class);
    private final WunschlisteneintragRepository wunschlisteRepository = mock(WunschlisteneintragRepository.class);
    private final LeseabschlussService leseabschlussService = mock(LeseabschlussService.class);
    private final TagebucheintragRepository tagebuchRepository = mock(TagebucheintragRepository.class);
    private final ChallengeBelohnungRepository belohnungRepository = mock(ChallengeBelohnungRepository.class);
    private final AuthenticatedUser authenticatedUser = mock(AuthenticatedUser.class);
    private final ChallengeService service = new ChallengeService(challengeRepository, teilnahmeRepository,
            bibliothekRepository, wunschlisteRepository, leseabschlussService, tagebuchRepository,
            belohnungRepository, authenticatedUser);

    // Bereitet einen angemeldeten Benutzer vor; Verwaltungsrechte werden pro Test gesetzt.
    @BeforeEach
    void vorbereiten() {
        SecurityContextHolder.clearContext();
        User benutzer = mock(User.class);
        when(benutzer.getId()).thenReturn(BENUTZER_ID);
        when(authenticatedUser.get()).thenReturn(Optional.of(benutzer));
        when(challengeRepository.save(any(Lesechallenge.class))).thenAnswer(aufruf -> aufruf.getArgument(0));
        when(teilnahmeRepository.saveAndFlush(any(ChallengeTeilnahme.class)))
                .thenAnswer(aufruf -> aufruf.getArgument(0));
        when(teilnahmeRepository.save(any(ChallengeTeilnahme.class)))
                .thenAnswer(aufruf -> aufruf.getArgument(0));
    }

    // Verhindert, dass eine Testanmeldung in andere Tests übernommen wird.
    @AfterEach
    void sicherheitskontextLeeren() {
        SecurityContextHolder.clearContext();
    }

    private void anmeldenMitRolle(String rolle) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("test", "test",
                        List.of(new SimpleGrantedAuthority(rolle))));
    }

    // Erstellt eine tägliche Challenge mit einem Ziel von 20 Seiten.
    private Lesechallenge challenge(LocalDate start, LocalDate ende) {
        Lesechallenge challenge = new Lesechallenge("Lesetag", "20 Seiten lesen",
                ChallengeTyp.TAEGLICHE_CHALLENGE, start, ende, 20, 50, "Leseroutine");
        ReflectionTestUtils.setField(challenge, "id", CHALLENGE_ID);
        return challenge;
    }

    private Lesechallenge gespeicherteChallenge(LocalDate start, LocalDate ende) {
        Lesechallenge challenge = challenge(start, ende);
        when(challengeRepository.findById(CHALLENGE_ID)).thenReturn(Optional.of(challenge));
        return challenge;
    }

    @Test
    void administratorKannChallengeErstellen() {
        anmeldenMitRolle("ROLE_ADMIN");

        Lesechallenge challenge = service.erstelleChallenge(" Lesetag ", "20 Seiten lesen",
                ChallengeTyp.TAEGLICHE_CHALLENGE, heute, heute, 20, 50, "Leseroutine");

        assertEquals("Lesetag", challenge.getTitel());
        assertEquals(20, challenge.getZielWert());
        assertEquals(50, challenge.getBelohnungPunkte());
        assertTrue(challenge.isAktiv());
        assertFalse(challenge.isGeloescht());
        verify(challengeRepository).save(challenge);
    }

    @Test
    void normalerBenutzerDarfKeineOffizielleChallengeErstellen() {
        anmeldenMitRolle("ROLE_USER");

        assertThrows(AccessDeniedException.class, () -> service.erstelleChallenge("Lesetag", "",
                ChallengeTyp.TAEGLICHE_CHALLENGE, heute, heute, 20, 50, "Leseroutine"));
        verify(challengeRepository, never()).save(any(Lesechallenge.class));
    }

    @Test
    void enddatumVorStartdatumWirdAbgelehnt() {
        anmeldenMitRolle("ROLE_ADMIN");

        assertThrows(IllegalArgumentException.class, () -> service.erstelleChallenge("Lesetag", "",
                ChallengeTyp.TAEGLICHE_CHALLENGE, heute, heute.minusDays(1), 20, 50, null));
        verify(challengeRepository, never()).save(any(Lesechallenge.class));
    }

    @Test
    void ungueltigerZielwertWirdAbgelehnt() {
        anmeldenMitRolle("ROLE_ADMIN");

        assertThrows(IllegalArgumentException.class, () -> service.erstelleChallenge("Lesetag", "",
                ChallengeTyp.TAEGLICHE_CHALLENGE, heute, heute, 0, 50, null));
        verify(challengeRepository, never()).save(any(Lesechallenge.class));
    }

    @Test
    void negativeBelohnungspunkteWerdenAbgelehnt() {
        anmeldenMitRolle("ROLE_ADMIN");

        assertThrows(IllegalArgumentException.class, () -> service.erstelleChallenge("Lesetag", "",
                ChallengeTyp.TAEGLICHE_CHALLENGE, heute, heute, 20, -1, null));
        verify(challengeRepository, never()).save(any(Lesechallenge.class));
    }

    @Test
    void beitrittErstelltAktiveTeilnahme() {
        Lesechallenge challenge = gespeicherteChallenge(heute, heute);
        when(teilnahmeRepository.findGesperrt(BENUTZER_ID, CHALLENGE_ID)).thenReturn(Optional.empty());
        when(teilnahmeRepository.findGesperrtByBenutzerIdAndStatus(BENUTZER_ID, TeilnahmeStatus.AKTIV))
                .thenReturn(List.of());

        ChallengeTeilnahme teilnahme = service.treteChallengeBei(BENUTZER_ID, CHALLENGE_ID);

        assertEquals(BENUTZER_ID, teilnahme.getBenutzerId());
        assertSame(challenge, teilnahme.getLesechallenge());
        assertEquals(TeilnahmeStatus.AKTIV, teilnahme.getStatus());
        assertEquals(heute, teilnahme.getBeitrittsdatum());
        verify(teilnahmeRepository).saveAndFlush(teilnahme);
    }

    @Test
    void erneuterBeitrittVerwendetVorhandeneTeilnahme() {
        Lesechallenge challenge = gespeicherteChallenge(heute.minusDays(2), heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge,
                heute.minusDays(2), TeilnahmeStatus.ABGEBROCHEN);
        when(teilnahmeRepository.findGesperrt(BENUTZER_ID, CHALLENGE_ID)).thenReturn(Optional.of(teilnahme));
        when(teilnahmeRepository.findGesperrtByBenutzerIdAndStatus(BENUTZER_ID, TeilnahmeStatus.AKTIV))
                .thenReturn(List.of());

        assertSame(teilnahme, service.treteChallengeBei(BENUTZER_ID, CHALLENGE_ID));
        assertEquals(TeilnahmeStatus.AKTIV, teilnahme.getStatus());
        // Das ursprüngliche Beitrittsdatum bleibt erhalten.
        assertEquals(heute.minusDays(2), teilnahme.getBeitrittsdatum());
        verify(teilnahmeRepository).saveAndFlush(teilnahme);
    }

    @Test
    void doppelteAktiveTeilnahmeWirdAbgelehnt() {
        Lesechallenge challenge = gespeicherteChallenge(heute, heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute, TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findGesperrt(BENUTZER_ID, CHALLENGE_ID)).thenReturn(Optional.of(teilnahme));

        assertThrows(IllegalStateException.class, () -> service.treteChallengeBei(BENUTZER_ID, CHALLENGE_ID));
        verify(teilnahmeRepository, never()).saveAndFlush(any(ChallengeTeilnahme.class));
    }

    @Test
    void abgelaufeneChallengeErlaubtKeinenBeitritt() {
        gespeicherteChallenge(heute.minusDays(2), heute.minusDays(1));

        assertThrows(IllegalArgumentException.class, () -> service.treteChallengeBei(BENUTZER_ID, CHALLENGE_ID));
        verify(teilnahmeRepository, never()).saveAndFlush(any(ChallengeTeilnahme.class));
    }

    @Test
    void fremderBenutzerDarfNichtBeitreten() {
        assertThrows(AccessDeniedException.class, () -> service.treteChallengeBei(2L, CHALLENGE_ID));
        verifyNoInteractions(teilnahmeRepository);
    }

    @Test
    void aktiveTeilnahmeKannAbgebrochenWerden() {
        Lesechallenge challenge = challenge(heute, heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute, TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findGesperrt(BENUTZER_ID, CHALLENGE_ID)).thenReturn(Optional.of(teilnahme));

        service.aendereTeilnahmeStatus(BENUTZER_ID, CHALLENGE_ID, TeilnahmeStatus.ABGEBROCHEN);

        assertEquals(TeilnahmeStatus.ABGEBROCHEN, teilnahme.getStatus());
        verify(teilnahmeRepository).save(teilnahme);
    }

    @Test
    void teilnehmerKannSichNichtSelbstAlsAbgeschlossenMarkieren() {
        Lesechallenge challenge = challenge(heute, heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute, TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findGesperrt(BENUTZER_ID, CHALLENGE_ID)).thenReturn(Optional.of(teilnahme));

        assertThrows(IllegalStateException.class, () -> service.aendereTeilnahmeStatus(
                BENUTZER_ID, CHALLENGE_ID, TeilnahmeStatus.ABGESCHLOSSEN));
        assertEquals(TeilnahmeStatus.AKTIV, teilnahme.getStatus());
        verify(teilnahmeRepository, never()).save(any(ChallengeTeilnahme.class));
    }

    @Test
    void fortschrittWirdInGanzenProzentBerechnet() {
        assertEquals(0, service.berechneFortschritt(0, 20));
        assertEquals(25, service.berechneFortschritt(5, 20));
        assertEquals(33, service.berechneFortschritt(1, 3));
        assertEquals(100, service.berechneFortschritt(20, 20));
        assertEquals(100, service.berechneFortschritt(30, 20));
        assertEquals(0, service.berechneFortschritt(20, 0));
    }

    @Test
    void taeglicheStatistikBeruecksichtigtNurTageImZeitraum() {
        LocalDate start = heute.minusDays(2);
        Lesechallenge challenge = challenge(start, heute);
        when(tagebuchRepository.findeTagessummen(BENUTZER_ID, start, heute))
                .thenReturn(List.of(new Object[]{start.minusDays(1), 500L},
                        new Object[]{start, 20L}, new Object[]{start.plusDays(1), 10L},
                        new Object[]{heute, 25L}));

        TaeglicheChallengeStatistik statistik = service.berechneTaeglicheStatistik(BENUTZER_ID, challenge);

        assertEquals(3L, statistik.vergangeneTage());
        assertEquals(2L, statistik.erfolgreicheTage());
        assertTrue(statistik.tageszielErreicht(heute));
        assertFalse(statistik.tageszielErreicht(start.plusDays(1)));
        assertFalse(statistik.seitenProTag().containsKey(start.minusDays(1)));
    }

    @Test
    void letzterChallengeTagIstNochVerfuegbar() {
        assertTrue(service.istVerfuegbar(challenge(heute, heute), heute));
        assertFalse(service.istVerfuegbar(challenge(heute.minusDays(1), heute.minusDays(1)), heute));
    }

    @Test
    void administratorKannChallengeDeaktivierenUndWiederAktivieren() {
        anmeldenMitRolle("ROLE_ADMIN");
        Lesechallenge challenge = gespeicherteChallenge(heute, heute);

        service.deaktiviereChallenge(CHALLENGE_ID);
        assertFalse(challenge.isAktiv());

        service.aktiviereChallenge(CHALLENGE_ID);
        assertTrue(challenge.isAktiv());
    }

    @Test
    void geloeschteChallengeWirdDeaktiviertWiederhergestellt() {
        anmeldenMitRolle("ROLE_ADMIN");
        Lesechallenge challenge = gespeicherteChallenge(heute, heute);

        service.loescheChallenge(CHALLENGE_ID);
        assertTrue(challenge.isGeloescht());
        assertFalse(challenge.isAktiv());
        service.stelleChallengeWiederHer(CHALLENGE_ID);
        assertFalse(challenge.isGeloescht());
        assertFalse(challenge.isAktiv());
        // Löschen und Wiederherstellen ändern nur den Zustand, nicht die vorhandenen Teilnahmen.
        verify(challengeRepository, never()).delete(any(Lesechallenge.class));
    }

    @Test
    void abgelaufeneChallengeKannNichtReaktiviertWerden() {
        anmeldenMitRolle("ROLE_ADMIN");
        Lesechallenge challenge = gespeicherteChallenge(heute.minusDays(2), heute.minusDays(1));
        challenge.setAktiv(false);

        assertThrows(IllegalStateException.class, () -> service.aktiviereChallenge(CHALLENGE_ID));
        assertFalse(challenge.isAktiv());
    }

    @Test
    void adminAnzeigeUnterscheidetAktiveAbgelaufeneUndGeloeschteChallenges() {
        anmeldenMitRolle("ROLE_ADMIN");
        Lesechallenge challenge = gespeicherteChallenge(heute.minusDays(2), heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute.minusDays(2), TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findByLesechallenge_Id(CHALLENGE_ID)).thenReturn(List.of(teilnahme));
        when(belohnungRepository.findByLesechallenge_Id(CHALLENGE_ID)).thenReturn(List.of());

        assertEquals("Aktiv", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());

        challenge.setEnddatum(heute.minusDays(1));
        assertEquals("Nicht abgeschlossen", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());

        challenge.setGeloescht(true);
        assertEquals("Nicht abgeschlossen", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());

        teilnahme.setStatus(TeilnahmeStatus.ABGESCHLOSSEN);
        assertEquals("Erfolgreich abgeschlossen", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());

        teilnahme.setStatus(TeilnahmeStatus.ABGEBROCHEN);
        assertEquals("Nicht teilgenommen", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());
    }

    @Test
    void vorhandeneBelohnungBehaeltErfolgreichenAdminStatusNachLoeschung() {
        anmeldenMitRolle("ROLE_ADMIN");
        Lesechallenge challenge = gespeicherteChallenge(heute, heute);
        challenge.setGeloescht(true);
        challenge.setAktiv(false);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute, TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findByLesechallenge_Id(CHALLENGE_ID)).thenReturn(List.of(teilnahme));
        when(belohnungRepository.findByLesechallenge_Id(CHALLENGE_ID))
                .thenReturn(List.of(new ChallengeBelohnung(BENUTZER_ID, challenge, 50, "Leseroutine", heute)));

        assertEquals("Erfolgreich abgeschlossen", service.findeAdminTeilnahmeAnzeigen(CHALLENGE_ID).get(0).status());
    }

    @Test
    void adminListeVerwendetZehnEintraegeProSeite() {
        anmeldenMitRolle("ROLE_ADMIN");
        PageRequest seitenanfrage = PageRequest.of(2, 10, Sort.by(Sort.Direction.DESC, "id"));
        Page<Lesechallenge> erwarteteSeite = Page.empty(seitenanfrage);
        when(challengeRepository.findByAktivTrueAndGeloeschtFalseAndEnddatumGreaterThanEqual(heute, seitenanfrage))
                .thenReturn(erwarteteSeite);

        assertSame(erwarteteSeite, service.findeAdminChallenges(true, false, 2));
        verify(challengeRepository).findByAktivTrueAndGeloeschtFalseAndEnddatumGreaterThanEqual(heute, seitenanfrage);
    }

    @Test
    void nichtAktiveAdminListeVerwendetAbfrageFuerDeaktivierteUndAbgelaufeneChallenges() {
        anmeldenMitRolle("ROLE_ADMIN");
        PageRequest seitenanfrage = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "id"));
        Page<Lesechallenge> erwarteteSeite = Page.empty(seitenanfrage);
        when(challengeRepository.findeDeaktivierteAdminChallenges(heute, seitenanfrage))
                .thenReturn(erwarteteSeite);

        assertSame(erwarteteSeite, service.findeAdminChallenges(false, false, 0));
        verify(challengeRepository).findeDeaktivierteAdminChallenges(heute, seitenanfrage);
    }

    // Bereitet eine aktive Teilnahme mit erreichtem Tagesziel für die Abschlussprüfung vor.
    private ChallengeTeilnahme teilnahmeMitErreichtemZiel() {
        Lesechallenge challenge = challenge(heute, heute);
        ChallengeTeilnahme teilnahme = new ChallengeTeilnahme(BENUTZER_ID, challenge, heute, TeilnahmeStatus.AKTIV);
        when(teilnahmeRepository.findGesperrtByBenutzerIdAndStatus(BENUTZER_ID, TeilnahmeStatus.AKTIV))
                .thenReturn(List.of(teilnahme));
        when(challengeRepository.findAllById(List.of(CHALLENGE_ID))).thenReturn(List.of(challenge));
        when(tagebuchRepository.findeTagessummen(BENUTZER_ID, heute, heute))
                .thenReturn(List.<Object[]>of(new Object[]{heute, 20L}));
        return teilnahme;
    }

    @Test
    void erreichtesZielWirdMitBelohnungAbgeschlossen() {
        ChallengeTeilnahme teilnahme = teilnahmeMitErreichtemZiel();
        when(belohnungRepository.findeBelohnteChallengeIds(BENUTZER_ID)).thenReturn(List.of());

        assertEquals(1, service.pruefeAbschluesse(BENUTZER_ID));
        assertEquals(TeilnahmeStatus.ABGESCHLOSSEN, teilnahme.getStatus());
        ArgumentCaptor<ChallengeBelohnung> belohnung = ArgumentCaptor.forClass(ChallengeBelohnung.class);
        verify(belohnungRepository).save(belohnung.capture());
        assertEquals(BENUTZER_ID, belohnung.getValue().getBenutzerId());
        assertEquals(CHALLENGE_ID, belohnung.getValue().getLesechallenge().getId());
        assertEquals(50, belohnung.getValue().getPunkte());
    }

    @Test
    void vorhandeneBelohnungWirdNichtErneutVergeben() {
        ChallengeTeilnahme teilnahme = teilnahmeMitErreichtemZiel();
        when(belohnungRepository.findeBelohnteChallengeIds(BENUTZER_ID)).thenReturn(List.of(CHALLENGE_ID));

        assertEquals(0, service.pruefeAbschluesse(BENUTZER_ID));
        assertEquals(TeilnahmeStatus.ABGESCHLOSSEN, teilnahme.getStatus());
        verify(belohnungRepository, never()).save(any(ChallengeBelohnung.class));
    }

    @Test
    void nichtErreichtesZielBleibtAktiv() {
        ChallengeTeilnahme teilnahme = teilnahmeMitErreichtemZiel();
        when(tagebuchRepository.findeTagessummen(BENUTZER_ID, heute, heute))
                .thenReturn(List.<Object[]>of(new Object[]{heute, 19L}));

        assertEquals(0, service.pruefeAbschluesse(BENUTZER_ID));
        assertEquals(TeilnahmeStatus.AKTIV, teilnahme.getStatus());
        verify(belohnungRepository, never()).save(any(ChallengeBelohnung.class));
    }

    @Test
    void buchChallengeZaehltNurAbschluesseImZeitraum() {
        LocalDate start = heute.withDayOfMonth(1);
        Lesechallenge challenge = new Lesechallenge("Monatsziel", "", ChallengeTyp.MONATSCHALLENGE,
                start, heute, 2, 50, "Monatsheld");
        User benutzer = authenticatedUser.get().orElseThrow();
        when(bibliothekRepository.countByBenutzerAndLesestatus(benutzer, Lesestatus.MOECHTE_ICH_LESEN))
                .thenReturn(3L);
        when(wunschlisteRepository.findBuchIdsByBenutzer(benutzer)).thenReturn(Set.of(101L));
        when(leseabschlussService.findeAbschluesse(BENUTZER_ID, start, heute, heute))
                .thenReturn(List.of(
                        new Buchabschluss(100L, "Testbuch", "123", heute, 200, 200L, heute),
                        new Buchabschluss(101L, "Altes Buch", "456", start.minusDays(1), 200, 200L, start.minusDays(1))));

        ChallengeStatistik statistik = service.berechneStatistik(benutzer, challenge);

        assertEquals(1, statistik.geleseneBuecher());
        assertEquals(2, statistik.zielBuecher());
        assertEquals(3, statistik.geplanteBuecher());
        assertEquals(1, statistik.wunschliste());
        assertEquals(50.0, statistik.fortschrittProzent(), 0.001);
        assertEquals(1, statistik.buecherProMonat().get(heute.getMonthValue() - 1));
    }
}
