//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.ChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.TaeglicheChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeTeilnahmeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.LesechallengeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ChallengeService {

    private final LesechallengeRepository challengeRepository;

    private final ChallengeTeilnahmeRepository teilnahmeRepository;

    private final BibliothekseintragRepository bibliothekRepository;

    private final TagebucheintragRepository tagebuchRepository;

    private final ChallengeBelohnungRepository belohnungRepository;

    private final AuthenticatedUser authenticatedUser;

    // Initialisiert ChallengeService.
    public ChallengeService(
            LesechallengeRepository challengeRepository,
            ChallengeTeilnahmeRepository teilnahmeRepository,
            BibliothekseintragRepository bibliothekRepository,
            TagebucheintragRepository tagebuchRepository,
            ChallengeBelohnungRepository belohnungRepository,
            AuthenticatedUser authenticatedUser) {

        this.challengeRepository = challengeRepository;
        this.teilnahmeRepository = teilnahmeRepository;
        this.bibliothekRepository = bibliothekRepository;
        this.tagebuchRepository = tagebuchRepository;
        this.belohnungRepository = belohnungRepository;
        this.authenticatedUser = authenticatedUser;
    }

    // Admin Bereich prüfen
    private void pruefeAdminBerechtigung() {

        Authentication authentication =
                SecurityContextHolder
                        .getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream()
                .noneMatch(authority ->
                        "ROLE_ADMIN".equals(
                                authority.getAuthority()
                        ))) {

            throw new AccessDeniedException(
                    "Nur Administratoren dürfen Challenges verwalten."
            );
        }
    }


    // Erstellt eine neue Challenge.
    @Transactional
    public Lesechallenge erstelleChallenge(
            String titel,
            String beschreibung,
            ChallengeTyp typ,
            LocalDate startdatum,
            LocalDate enddatum,
            Integer zielWert,
            Integer belohnungPunkte,
            String abzeichenName) {

        pruefeAdminBerechtigung();

        validiereChallenge(titel, beschreibung, typ, startdatum, enddatum, zielWert, belohnungPunkte, abzeichenName);

        Lesechallenge challenge = new Lesechallenge(
                titel.trim(),
                beschreibung,
                typ,
                startdatum,
                enddatum,
                zielWert,
                belohnungPunkte,
                abzeichenName
        );

        challenge.setAktiv(true);

        return challengeRepository.save(challenge);
    }


    // Liefert nicht gelöschte Challenges.
    @Transactional(readOnly = true)
    public List<Lesechallenge> findeAlleChallenges() {

        return challengeRepository.findAll().stream().filter(c -> !c.isGeloescht()).toList();
    }

    // Findet eine Challenge anhand ihrer ID.
    @Transactional(readOnly = true)
    public Lesechallenge findeChallenge(Long challengeId) {

        if (challengeId == null) {
            throw new IllegalArgumentException(
                    "Eine Challenge-ID ist erforderlich."
            );
        }

        return challengeRepository
                .findById(challengeId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Challenge wurde nicht gefunden."
                        )
                );
    }


    // Registriert die Teilnahme des angemeldeten Benutzers.
    @Transactional
    public ChallengeTeilnahme treteChallengeBei(
            Long benutzerId,
            Long challengeId) {

        pruefeBenutzerId(benutzerId);

        Lesechallenge challenge = findeChallenge(challengeId);

        if (challenge.isGeloescht() || !challenge.isAktiv()) {
            throw new IllegalArgumentException(
                    "Diese Challenge ist nicht mehr aktiv."
            );
        }

        LocalDate heute = LocalDate.now();

        if (challenge.getEnddatum() != null
                && heute.isAfter(challenge.getEnddatum())) {

            throw new IllegalArgumentException(
                    "Diese Challenge ist bereits beendet."
            );
        }

        // Verwendet eine bestehende Teilnahme erneut, statt ein Duplikat anzulegen.
        ChallengeTeilnahme teilnahme = teilnahmeRepository
                .findGesperrt(benutzerId, challengeId)
                .orElse(null);

        if (belohnungRepository.existsByBenutzerIdAndLesechallenge_Id(benutzerId, challengeId)) {
            throw new IllegalStateException("Du hast diese Challenge bereits abgeschlossen.");
        }

        if (teilnahme == null) {
            teilnahme = new ChallengeTeilnahme(
                    benutzerId, challenge, heute, TeilnahmeStatus.AKTIV);
        } else if (teilnahme.getStatus() == TeilnahmeStatus.ABGEBROCHEN) {
            // Das ursprüngliche Beitrittsdatum bleibt erhalten.
            teilnahme.setStatus(TeilnahmeStatus.AKTIV);
        } else if (teilnahme.getStatus() == TeilnahmeStatus.ABGESCHLOSSEN) {
            throw new IllegalStateException("Du hast diese Challenge bereits abgeschlossen.");
        } else {
            throw new IllegalStateException("Du nimmst bereits an dieser Challenge teil.");
        }

        ChallengeTeilnahme gespeichert = teilnahmeRepository.saveAndFlush(teilnahme);
        pruefeAbschluesse(benutzerId);
        return gespeichert;
    }


    // Liefert die eigenen Teilnahmen.
    @Transactional(readOnly = true)
    public List<ChallengeTeilnahme> findeMeineTeilnahmen(
            Long benutzerId) {

        pruefeBenutzerId(benutzerId);

        List<ChallengeTeilnahme> teilnahmen = teilnahmeRepository.findByBenutzerId(benutzerId);
        // Initialisiert die Challenges für die Anzeige der Teilnahmehistorie.
        teilnahmen.forEach(t -> org.hibernate.Hibernate.initialize(t.getLesechallenge()));
        return teilnahmen;
    }

    // Beendet eine eigene aktive Teilnahme.
    @Transactional
    public ChallengeTeilnahme aendereTeilnahmeStatus(
            Long benutzerId,
            Long challengeId,
            TeilnahmeStatus neuerStatus) {

        pruefeBenutzerId(benutzerId);

        if (challengeId == null || neuerStatus == null) {
            throw new IllegalArgumentException(
                    "Challenge und Status sind erforderlich."
            );
        }

        ChallengeTeilnahme teilnahme =
                teilnahmeRepository
                        .findGesperrt(
                                benutzerId,
                                challengeId
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Teilnahme wurde nicht gefunden."
                                )
                        );

        if (neuerStatus != TeilnahmeStatus.ABGEBROCHEN || teilnahme.getStatus() != TeilnahmeStatus.AKTIV) {
            throw new IllegalStateException("Nur aktive Teilnahmen können beendet werden.");
        }
        teilnahme.setStatus(TeilnahmeStatus.ABGEBROCHEN);
        return teilnahmeRepository.save(teilnahme);
    }

    // Berechnet den Fortschritt einer Buchchallenge.
    @Transactional(readOnly = true)
    public ChallengeStatistik berechneStatistik(
            User benutzer,
            Lesechallenge challenge) {

        if (benutzer == null || challenge == null) {
            throw new IllegalArgumentException(
                    "Benutzer und Challenge sind erforderlich."
            );
        }

        pruefeBenutzerId(benutzer.getId());

        if (challenge.getTyp()
                == ChallengeTyp.TAEGLICHE_CHALLENGE) {

            return ChallengeStatistik.ohneDaten();
        }

        List<Bibliothekseintrag> eintraege =
                bibliothekRepository.findByBenutzer(benutzer);

        LocalDate start = challenge.getStartdatum();
        LocalDate ende = challenge.getEnddatum();

        int geleseneBuecher = 0;
        int geplanteBuecher = 0;

        List<Integer> buecherProMonat = new ArrayList<>();

        for (int monat = 1; monat <= 12; monat++) {
            buecherProMonat.add(0);
        }

        for (Bibliothekseintrag eintrag : eintraege) {

            if (eintrag.getLesestatus()
                    == Lesestatus.MOECHTE_ICH_LESEN) {

                geplanteBuecher++;
            }

            if (eintrag.getLesestatus()
                    != Lesestatus.GELESEN) {

                continue;
            }

            LocalDate beendetAm = eintrag.getBeendetAm();

            if (beendetAm == null) {
                continue;
            }

            boolean imZeitraum =
                    !beendetAm.isBefore(start)
                            && !beendetAm.isAfter(ende) && !beendetAm.isAfter(LocalDate.now());

            if (!imZeitraum) {
                continue;
            }

            geleseneBuecher++;

            int monatsIndex = beendetAm.getMonthValue() - 1;

            buecherProMonat.set(
                    monatsIndex,
                    buecherProMonat.get(monatsIndex) + 1
            );
        }

        Integer monatsziel = null;

        if (challenge.getTyp()
                == ChallengeTyp.MONATSCHALLENGE) {

            monatsziel = challenge.getZielWert();
        }

        Double lesetempo = null;

        return new ChallengeStatistik(
                challenge.getZielWert(),
                geleseneBuecher,
                geplanteBuecher,
                geplanteBuecher,
                monatsziel,
                lesetempo,
                buecherProMonat
        );
    }


    // Berechnet den täglichen Lesefortschritt.
    @Transactional(readOnly = true)
    public TaeglicheChallengeStatistik berechneTaeglicheStatistik(
            Long benutzerId,
            Lesechallenge challenge) {

        pruefeBenutzerId(benutzerId);

        if (challenge == null
                || challenge.getTyp()
                != ChallengeTyp.TAEGLICHE_CHALLENGE) {

            throw new IllegalArgumentException(
                    "Eine tägliche Challenge ist erforderlich."
            );
        }

        int zielSeitenProTag = challenge.getZielWert();

        LocalDate start = challenge.getStartdatum();
        LocalDate ende = challenge.getEnddatum();
        LocalDate heute = LocalDate.now();

        LocalDate letzterTag =
                heute.isBefore(ende) ? heute : ende;

        if (letzterTag.isBefore(start)) {

            return new TaeglicheChallengeStatistik(
                    zielSeitenProTag,
                    0,
                    0,
                    Map.of()
            );
        }

        List<Tagebucheintrag> eintraege =
                tagebuchRepository
                        .findByBenutzerIdAndDatumBetween(
                                benutzerId,
                                start,
                                letzterTag
                        );

        Map<LocalDate, Integer> seitenProTag =
                new HashMap<>();

        for (Tagebucheintrag eintrag : eintraege) {

            if (eintrag.getDatum() == null) {
                continue;
            }

            Integer seiten = eintrag.getGeleseneSeiten();

            if (seiten == null || seiten <= 0) {
                continue;
            }

            seitenProTag.merge(
                    eintrag.getDatum(),
                    seiten,
                    Integer::sum
            );
        }

        long vergangeneTage =
                ChronoUnit.DAYS.between(
                        start,
                        letzterTag
                ) + 1;

        long erfolgreicheTage = 0;

        for (LocalDate datum = start;
             !datum.isAfter(letzterTag);
             datum = datum.plusDays(1)) {

            int geleseneSeiten =
                    seitenProTag.getOrDefault(datum, 0);

            if (geleseneSeiten >= zielSeitenProTag) {
                erfolgreicheTage++;
            }
        }

        return new TaeglicheChallengeStatistik(
                zielSeitenProTag,
                vergangeneTage,
                erfolgreicheTage,
                seitenProTag
        );
    }


    // Deaktiviert eine vorhandene Challenge.
    @Transactional
    public void deaktiviereChallenge(Long challengeId) {
        pruefeAdminBerechtigung();
        Lesechallenge challenge = ladeBearbeitbareChallenge(challengeId);
        challenge.setAktiv(false);
    }

    // Löscht eine Challenge logisch und erhält alle Beziehungen.
    @Transactional
    public void loescheChallenge(Long challengeId) {
        pruefeAdminBerechtigung();
        Lesechallenge challenge = findeChallenge(challengeId);
        challenge.setAktiv(false);
        challenge.setGeloescht(true);
    }

    // Stellt eine gelöschte Challenge als deaktiviert wieder her.
    @Transactional
    public void stelleChallengeWiederHer(Long challengeId) {
        pruefeAdminBerechtigung();
        Lesechallenge challenge = findeChallenge(challengeId);
        challenge.setAktiv(false);
        challenge.setGeloescht(false);
    }

    // Liefert alle Challenges einschließlich gelöschter Datensätze für Administratoren.
    @Transactional(readOnly = true)
    public List<Lesechallenge> findeAdminChallenges() {
        pruefeAdminBerechtigung();
        return challengeRepository.findAll();
    }

    // Liefert die Teilnahmen einer Challenge für Administratoren.
    @Transactional(readOnly = true)
    public List<ChallengeTeilnahme> findeChallengeTeilnahmen(Long challengeId) {
        pruefeAdminBerechtigung();
        findeChallenge(challengeId);
        return teilnahmeRepository.findByLesechallenge_Id(challengeId);
    }

    // Prüft, ob die Bedingungen einer Challenge bereits verwendet wurden.
    @Transactional(readOnly = true)
    public boolean hatChallengeHistorie(Long challengeId) {
        pruefeAdminBerechtigung();
        return !teilnahmeRepository.findByLesechallenge_Id(challengeId).isEmpty()
                || !belohnungRepository.findByLesechallenge_Id(challengeId).isEmpty();
    }

    // Lädt eine nicht gelöschte Challenge.
    private Lesechallenge ladeBearbeitbareChallenge(Long challengeId) {
        Lesechallenge challenge = findeChallenge(challengeId);
        if (challenge.isGeloescht()) throw new IllegalStateException("Bitte die Challenge zuerst wiederherstellen.");
        return challenge;
    }

    // Aktualisiert eine Challenge und schützt bereits vereinbarte Bedingungen.
    @Transactional
    public Lesechallenge bearbeiteChallenge(Long id, String titel, String beschreibung,
                                            ChallengeTyp typ, LocalDate startdatum, LocalDate enddatum, Integer zielWert,
                                            Integer belohnungPunkte, String abzeichenName) {
        pruefeAdminBerechtigung();
        Lesechallenge c = ladeBearbeitbareChallenge(id);
        validiereChallenge(titel, beschreibung, typ, startdatum, enddatum, zielWert, belohnungPunkte, abzeichenName);
        if (hatChallengeHistorie(id) && (typ != c.getTyp()
                || !Objects.equals(startdatum, c.getStartdatum())
                || !Objects.equals(enddatum, c.getEnddatum())
                || !Objects.equals(zielWert, c.getZielWert())
                || !Objects.equals(belohnungPunkte, c.getBelohnungPunkte())
                || !Objects.equals(abzeichenName, c.getAbzeichenName()))) {
            throw new IllegalStateException("Bei vorhandenen Teilnahmen oder Belohnungen dürfen nur Titel und Beschreibung geändert werden.");
        }
        c.setTitel(titel.trim());
        c.setBeschreibung(beschreibung);
        c.setTyp(typ);
        c.setStartdatum(startdatum);
        c.setEnddatum(enddatum);
        c.setZielWert(zielWert);
        c.setBelohnungPunkte(belohnungPunkte);
        c.setAbzeichenName(abzeichenName);
        return challengeRepository.save(c);
    }

    // Validiert die Daten beim Erstellen und Bearbeiten.
    private void validiereChallenge(String titel, String beschreibung, ChallengeTyp typ,
                                    LocalDate startdatum, LocalDate enddatum, Integer zielWert,
                                    Integer belohnungPunkte, String abzeichenName) {
        if (titel == null || titel.isBlank()) {
            throw new IllegalArgumentException(
                    "Ein Challenge-Titel ist erforderlich."
            );
        }

        if (typ == null) {
            throw new IllegalArgumentException(
                    "Bitte einen Challenge-Typ auswählen."
            );
        }

        if (startdatum == null || enddatum == null) {
            throw new IllegalArgumentException(
                    "Startdatum und Enddatum sind erforderlich."
            );
        }

        if (enddatum.isBefore(startdatum)) {
            throw new IllegalArgumentException(
                    "Das Enddatum darf nicht vor dem Startdatum liegen."
            );
        }

        if (zielWert == null || zielWert <= 0) {
            throw new IllegalArgumentException(
                    "Der Zielwert muss größer als null sein."
            );
        }

        if (belohnungPunkte == null
                || belohnungPunkte < 0) {

            throw new IllegalArgumentException(
                    "Belohnungspunkte dürfen nicht negativ sein."
            );
        }

        if ((typ == ChallengeTyp.JAHRESCHALLENGE
                || typ == ChallengeTyp.MONATSCHALLENGE)
                && startdatum.getYear() != enddatum.getYear()) {

            throw new IllegalArgumentException(
                    "Diese Challenge muss innerhalb eines Kalenderjahres liegen."
            );
        }

        if (titel.trim().length() > 150 || (beschreibung != null && beschreibung.length() > 2000)
                || (abzeichenName != null && abzeichenName.length() > 100)) {
            throw new IllegalArgumentException("Ein Textfeld ist zu lang.");
        }
    }

    // Prüft die Identität des angemeldeten Benutzers.
    private void pruefeBenutzerId(Long benutzerId) {

        if (benutzerId == null || benutzerId <= 0) {
            throw new IllegalArgumentException(
                    "Eine gültige Benutzer-ID ist erforderlich."
            );
        }

        User angemeldeterBenutzer = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException(
                        "Bitte zuerst anmelden."));

        if (!benutzerId.equals(angemeldeterBenutzer.getId())) {
            throw new AccessDeniedException(
                    "Zugriff auf einen anderen Benutzer ist nicht erlaubt.");
        }
    }

    // Prüft aktive Teilnahmen und speichert verdiente Belohnungen einmalig.
    @Transactional
    public int pruefeAbschluesse(Long benutzerId) {
        pruefeBenutzerId(benutzerId);
        User benutzer = authenticatedUser.get().orElseThrow();
        int anzahl = 0;
        for (ChallengeTeilnahme teilnahme : teilnahmeRepository.findGesperrtByBenutzerId(benutzerId)) {
            Lesechallenge challenge = teilnahme.getLesechallenge();
            if (teilnahme.getStatus() != TeilnahmeStatus.AKTIV || challenge.isGeloescht() || !challenge.isAktiv()
                    || LocalDate.now().isBefore(challenge.getStartdatum())) continue;
            boolean fertig;
            if (challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE) {
                long tage = ChronoUnit.DAYS.between(challenge.getStartdatum(), challenge.getEnddatum()) + 1;
                fertig = berechneTaeglicheStatistik(benutzerId, challenge).erfolgreicheTage() == tage;
            } else {
                Integer gelesen = berechneStatistik(benutzer, challenge).geleseneBuecher();
                fertig = gelesen != null && gelesen >= challenge.getZielWert();
            }
            if (fertig) {
                if (!belohnungRepository.existsByBenutzerIdAndLesechallenge_Id(benutzerId, challenge.getId())) {
                    belohnungRepository.save(new ChallengeBelohnung(benutzerId, challenge,
                            challenge.getBelohnungPunkte(), challenge.getAbzeichenName(), LocalDate.now()));
                    anzahl++;
                }
                teilnahme.setStatus(TeilnahmeStatus.ABGESCHLOSSEN);
            }
        }
        return anzahl;
    }

    // Aktiviert eine deaktivierte Challenge erneut.
    @Transactional
    public void aktiviereChallenge(Long challengeId) {
        pruefeAdminBerechtigung();
        Lesechallenge challenge = ladeBearbeitbareChallenge(challengeId);
        if (challenge.getEnddatum().isBefore(LocalDate.now())) throw new IllegalStateException("Die Challenge ist bereits beendet.");
        challenge.setAktiv(true);
        challengeRepository.save(challenge);
    }

    // Enthält eine Challenge und den persönlichen Teilnahmestatus.
    public record ChallengeAnzeige(Lesechallenge challenge, TeilnahmeStatus status) {}

    // Prüft, ob eine Challenge noch zur Teilnahme verfügbar ist.
    public boolean istVerfuegbar(Lesechallenge challenge, LocalDate heute) {
        return challenge.isAktiv() && !challenge.isGeloescht()
                && challenge.getEnddatum() != null && !challenge.getEnddatum().isBefore(heute);
    }

    // Liefert verfügbare Challenges oder die persönliche Teilnahmehistorie.
    @Transactional(readOnly = true)
    public List<ChallengeAnzeige> findeChallengeAnzeigen(Long benutzerId, boolean historie) {
        pruefeBenutzerId(benutzerId);
        Map<Long, TeilnahmeStatus> status = new HashMap<>();
        Map<Long, Lesechallenge> challenges = new LinkedHashMap<>();
        findeAlleChallenges().forEach(c -> challenges.put(c.getId(), c));
        for (ChallengeTeilnahme t : findeMeineTeilnahmen(benutzerId)) {
            Lesechallenge c = t.getLesechallenge();
            status.put(c.getId(), t.getStatus());
            challenges.putIfAbsent(c.getId(), c);
            // Initialisiert auch gelöschte Challenges innerhalb der Transaktion.
            challenges.get(c.getId()).getTitel();
        }
        LocalDate heute = LocalDate.now();
        return challenges.values().stream()
                .filter(c -> historie
                        ? status.get(c.getId()) != null && (status.get(c.getId()) == TeilnahmeStatus.ABGESCHLOSSEN || !istVerfuegbar(c, heute))
                        : istVerfuegbar(c, heute) && status.get(c.getId()) != TeilnahmeStatus.ABGESCHLOSSEN)
                .sorted(Comparator.comparing(Lesechallenge::getId).reversed())
                .map(c -> new ChallengeAnzeige(c, status.get(c.getId())))
                .toList();
    }

    // Liefert die Challenges der ausgewählten Verwaltungsgruppe.
    @Transactional(readOnly = true)
    public List<Lesechallenge> findeAdminChallenges(boolean aktiv, boolean geloescht) {
        return findeAdminChallenges().stream()
                .filter(c -> geloescht ? c.isGeloescht() : !c.isGeloescht() && c.isAktiv() == aktiv)
                .toList();
    }

    // Berechnet den Fortschritt einer Challenge in ganzen Prozent.
    public int berechneFortschritt(int gelesen, int ziel) {
        return ziel <= 0 ? 0 : (int) Math.min(100, (100L * gelesen) / ziel);
    }

}
