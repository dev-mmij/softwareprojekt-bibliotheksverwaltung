//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.ChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.TaeglicheChallengeStatistik;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTeilnahme;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeTyp;
import com.softwareprojekt.gruppe8.tagebuch.domain.Lesechallenge;
import com.softwareprojekt.gruppe8.tagebuch.domain.TeilnahmeStatus;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeTeilnahmeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.LesechallengeRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.HashSet;
import java.util.Set;

@Service
public class ChallengeService {

    private final LesechallengeRepository challengeRepository;

    private final ChallengeTeilnahmeRepository teilnahmeRepository;

    private final BibliothekseintragRepository bibliothekRepository;
    private final WunschlisteneintragRepository wunschlisteRepository;
    private final LeseabschlussService leseabschlussService;

    private final TagebucheintragRepository tagebuchRepository;

    private final ChallengeBelohnungRepository belohnungRepository;

    private final AuthenticatedUser authenticatedUser;

    private final ThreadLocal<Long> zurueckgestellteAbschlusspruefung = new ThreadLocal<>();

    // Initialisiert ChallengeService.
    public ChallengeService(
            LesechallengeRepository challengeRepository,
            ChallengeTeilnahmeRepository teilnahmeRepository,
            BibliothekseintragRepository bibliothekRepository,
            WunschlisteneintragRepository wunschlisteRepository,
            LeseabschlussService leseabschlussService,
            TagebucheintragRepository tagebuchRepository,
            ChallengeBelohnungRepository belohnungRepository,
            AuthenticatedUser authenticatedUser) {

        this.challengeRepository = challengeRepository;
        this.teilnahmeRepository = teilnahmeRepository;
        this.bibliothekRepository = bibliothekRepository;
        this.wunschlisteRepository = wunschlisteRepository;
        this.leseabschlussService = leseabschlussService;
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

        return List.copyOf(challengeRepository.findByGeloeschtFalse());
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChallengeTeilnahme treteChallengeBei(
            Long benutzerId,
            Long challengeId) {

        User benutzer = pruefeBenutzerId(benutzerId);
        teilnahmeRepository.sperreBenutzer(benutzerId);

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
        pruefeAbschluesseGesperrt(benutzer);
        return gespeichert;
    }


    // Liefert die eigenen Teilnahmen.
    @Transactional(readOnly = true)
    public List<ChallengeTeilnahme> findeMeineTeilnahmen(
            Long benutzerId) {

        pruefeBenutzerId(benutzerId);

        // Initialisiert die Challenges für die Anzeige der Teilnahmehistorie.
        return teilnahmeRepository.findByBenutzerId(benutzerId);
    }

    // Beendet eine eigene aktive Teilnahme.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ChallengeTeilnahme aendereTeilnahmeStatus(
            Long benutzerId,
            Long challengeId,
            TeilnahmeStatus neuerStatus) {

        pruefeBenutzerId(benutzerId);
        teilnahmeRepository.sperreBenutzer(benutzerId);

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

        User aktuell = pruefeBenutzerId(benutzer.getId());

        if (challenge.getTyp()
                == ChallengeTyp.TAEGLICHE_CHALLENGE) {

            return ChallengeStatistik.ohneDaten();
        }

        return berechneBuchstatistik(challenge, ladeBuchstatistikDaten(aktuell, List.of(challenge), LocalDate.now()));
    }

    private record BuchstatistikDaten(List<LocalDate> abschluesse, int geplant, int wunschliste) {}

    private BuchstatistikDaten ladeBuchstatistikDaten(User benutzer, List<Lesechallenge> challenges, LocalDate heute) {
        List<LocalDate> abschluesse = ladeBuchabschluesse(benutzer.getId(), challenges, heute);
        int geplant = Math.toIntExact(bibliothekRepository.countByBenutzerAndLesestatus(
                benutzer, Lesestatus.MOECHTE_ICH_LESEN));
        int wunschliste = wunschlisteRepository.findBuchIdsByBenutzer(benutzer).size();
        return new BuchstatistikDaten(abschluesse, geplant, wunschliste);
    }

    private List<LocalDate> ladeBuchabschluesse(Long benutzerId, List<Lesechallenge> buchchallenges, LocalDate heute) {
        if (buchchallenges.isEmpty()) {
            return List.of();
        }
        LocalDate start = buchchallenges.stream().map(Lesechallenge::getStartdatum).min(LocalDate::compareTo).orElseThrow();
        LocalDate ende = buchchallenges.stream().map(Lesechallenge::getEnddatum).max(LocalDate::compareTo).orElseThrow();
        return leseabschlussService.findeAbschluesse(benutzerId, start, ende, heute)
                .stream().map(Buchabschluss::datum).toList();
    }

    private ChallengeStatistik berechneBuchstatistik(Lesechallenge challenge, BuchstatistikDaten daten) {
        int geleseneBuecher = 0;
        List<Integer> buecherProMonat = new ArrayList<>();
        for (int monat = 0; monat < 12; monat++) {
            buecherProMonat.add(0);
        }

        for (LocalDate datum : daten.abschluesse()) {
            if (!liegtImZeitraum(datum, challenge)) {
                continue;
            }
            geleseneBuecher++;
            int monatsIndex = datum.getMonthValue() - 1;
            buecherProMonat.set(monatsIndex, buecherProMonat.get(monatsIndex) + 1);
        }

        Integer monatsziel = challenge.getTyp() == ChallengeTyp.MONATSCHALLENGE ? challenge.getZielWert() : null;
        return new ChallengeStatistik(challenge.getZielWert(), geleseneBuecher, daten.geplant(),
                daten.wunschliste(), monatsziel, null, buecherProMonat);
    }

    private boolean liegtImZeitraum(LocalDate datum, Lesechallenge challenge) {
        return !datum.isBefore(challenge.getStartdatum()) && !datum.isAfter(challenge.getEnddatum());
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

        LocalDate heute = LocalDate.now();
        return berechneTaeglicheStatistik(challenge, heute,
                ladeTagessummen(benutzerId, List.of(challenge), heute));
    }

    // Lädt die Tagessummen für alle täglichen Challenges gemeinsam.
    private Map<LocalDate, Integer> ladeTagessummen(Long benutzerId, List<Lesechallenge> challenges, LocalDate heute) {
        List<Lesechallenge> taegliche = challenges.stream()
                .filter(c -> c.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE)
                .filter(c -> !c.getStartdatum().isAfter(heute)).toList();
        if (taegliche.isEmpty()) return Map.of();
        LocalDate start = taegliche.stream().map(Lesechallenge::getStartdatum).min(LocalDate::compareTo).orElseThrow();
        LocalDate ende = taegliche.stream().map(Lesechallenge::getEnddatum).max(LocalDate::compareTo).orElseThrow();
        if (ende.isAfter(heute)) ende = heute;
        if (ende.isBefore(start)) return Map.of();
        Map<LocalDate, Integer> summen = new HashMap<>();
        for (Object[] zeile : tagebuchRepository.findeTagessummen(benutzerId, start, ende)) {
            summen.put((LocalDate) zeile[0], Math.toIntExact(((Number) zeile[1]).longValue()));
        }
        return summen;
    }

    // Berechnet eine tägliche Challenge anhand der bereits geladenen Tagessummen.
    private TaeglicheChallengeStatistik berechneTaeglicheStatistik(Lesechallenge challenge,
                                                                   LocalDate heute, Map<LocalDate, Integer> tagessummen) {
        int zielSeitenProTag = challenge.getZielWert();
        LocalDate start = challenge.getStartdatum();
        LocalDate ende = challenge.getEnddatum();
        LocalDate letzterTag = heute.isBefore(ende) ? heute : ende;
        if (letzterTag.isBefore(start)) {
            return new TaeglicheChallengeStatistik(zielSeitenProTag, 0, 0, Map.of());
        }
        Map<LocalDate, Integer> seitenProTag = new HashMap<>();
        tagessummen.forEach((datum, seiten) -> {
            if (!datum.isBefore(start) && !datum.isAfter(letzterTag)) {
                seitenProTag.put(datum, seiten);
            }
        });
        long vergangeneTage = ChronoUnit.DAYS.between(start, letzterTag) + 1;
        long erfolgreicheTage = seitenProTag.values().stream()
                .filter(seiten -> seiten >= zielSeitenProTag).count();
        return new TaeglicheChallengeStatistik(zielSeitenProTag, vergangeneTage, erfolgreicheTage, seitenProTag);
    }

    // Enthält den Fortschritt einer Buchchallenge oder einer täglichen Challenge.
    public record ChallengeFortschritt(ChallengeStatistik buchstatistik,
                                       TaeglicheChallengeStatistik tagesstatistik,
                                       int heuteGeleseneSeiten) {
        public ChallengeFortschritt(ChallengeStatistik buchstatistik,
                                    TaeglicheChallengeStatistik tagesstatistik) {
            this(buchstatistik, tagesstatistik, 0);
        }
    }

    // Lädt je Datenquelle gemeinsame Zahlen für alle angezeigten Challenges.
    @Transactional(readOnly = true)
    public Map<Long, ChallengeFortschritt> berechneFortschritte(Long benutzerId, List<Lesechallenge> challenges) {
        User benutzer = pruefeBenutzerId(benutzerId);
        LocalDate heute = LocalDate.now();
        return berechneFortschritte(benutzer, challenges, heute);
    }

    // Verwendet dieselben Daten für alle Fortschrittsberechnungen einer Operation.
    private Map<Long, ChallengeFortschritt> berechneFortschritte(User benutzer, List<Lesechallenge> challenges, LocalDate heute) {
        List<Lesechallenge> buchchallenges = challenges.stream()
                .filter(c -> c.getTyp() != ChallengeTyp.TAEGLICHE_CHALLENGE).toList();
        BuchstatistikDaten buchdaten = buchchallenges.isEmpty()
                ? null : ladeBuchstatistikDaten(benutzer, buchchallenges, heute);
        Map<LocalDate, Integer> tagessummen = ladeTagessummen(benutzer.getId(), challenges, heute);
        Map<Long, ChallengeFortschritt> fortschritte = new HashMap<>();
        for (Lesechallenge challenge : challenges) {
            ChallengeFortschritt fortschritt = challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE
                    ? new ChallengeFortschritt(null, berechneTaeglicheStatistik(challenge, heute, tagessummen),
                    heute.isBefore(challenge.getStartdatum()) || heute.isAfter(challenge.getEnddatum())
                            ? 0 : Math.max(0, tagessummen.getOrDefault(heute, 0)))
                    : new ChallengeFortschritt(berechneBuchstatistik(challenge, buchdaten), null);
            fortschritte.put(challenge.getId(), fortschritt);
        }
        return fortschritte;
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

    // Enthält den für die Verwaltung ermittelten Teilnahmestatus.
    public record AdminTeilnahmeAnzeige(Long benutzerId, LocalDate beitrittsdatum, String status) {}

    // Lädt die Teilnehmer und ihre tatsächlichen Anzeigestatus ohne Schreiboperationen.
    @Transactional(readOnly = true)
    public List<AdminTeilnahmeAnzeige> findeAdminTeilnahmeAnzeigen(Long challengeId) {
        pruefeAdminBerechtigung();
        Lesechallenge challenge = findeChallenge(challengeId);
        LocalDate heute = LocalDate.now();
        List<ChallengeTeilnahme> teilnahmen = teilnahmeRepository.findByLesechallenge_Id(challengeId);
        if (teilnahmen.isEmpty()) return List.of();

        // Bereits vergebene Belohnungen bleiben auch nach einer Löschung gültig.
        Set<Long> belohnteBenutzer = new HashSet<>();
        for (ChallengeBelohnung belohnung : belohnungRepository.findByLesechallenge_Id(challengeId)) {
            belohnteBenutzer.add(belohnung.getBenutzerId());
        }
        return teilnahmen.stream()
                .map(t -> new AdminTeilnahmeAnzeige(t.getBenutzerId(), t.getBeitrittsdatum(),
                        anzeigeAdminTeilnahmeStatus(challenge, t.getStatus(), heute,
                                belohnteBenutzer.contains(t.getBenutzerId()))))
                .toList();
    }

    // Unterscheidet den gespeicherten Teilnahmestatus vom aktuellen Challenge-Zustand.
    private String anzeigeAdminTeilnahmeStatus(Lesechallenge challenge, TeilnahmeStatus status,
                                               LocalDate heute, boolean belohnt) {
        if (belohnt || status == TeilnahmeStatus.ABGESCHLOSSEN) return "Erfolgreich abgeschlossen";
        if (status == null || status == TeilnahmeStatus.ABGEBROCHEN) return "Nicht teilgenommen";
        if (!istVerfuegbar(challenge, heute)) return "Nicht abgeschlossen";
        return "Aktiv";
    }

    // Prüft, ob die Bedingungen einer Challenge bereits verwendet wurden.
    @Transactional(readOnly = true)
    public boolean hatChallengeHistorie(Long challengeId) {
        pruefeAdminBerechtigung();
        return teilnahmeRepository.existsByLesechallenge_Id(challengeId)
                || belohnungRepository.existsByLesechallenge_Id(challengeId);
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
    private User pruefeBenutzerId(Long benutzerId) {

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
        return angemeldeterBenutzer;
    }

    // Stellt die synchrone Abschlussprüfung der Bibliothek bis zum Speichern des Lesedatums zurück.
    @Transactional(propagation = Propagation.MANDATORY)
    public void mitZurueckgestellterAbschlusspruefung(Long benutzerId, Runnable aenderung) {
        pruefeBenutzerId(benutzerId);
        Objects.requireNonNull(aenderung, "Eine Änderung ist erforderlich.");
        Long vorher = zurueckgestellteAbschlusspruefung.get();
        zurueckgestellteAbschlusspruefung.set(benutzerId);
        try {
            aenderung.run();
        } finally {
            if (vorher == null) {
                zurueckgestellteAbschlusspruefung.remove();
            } else {
                zurueckgestellteAbschlusspruefung.set(vorher);
            }
        }
    }

    // Prüft aktive Teilnahmen und speichert verdiente Belohnungen einmalig.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int pruefeAbschluesse(Long benutzerId) {
        User benutzer = pruefeBenutzerId(benutzerId);
        if (benutzerId.equals(zurueckgestellteAbschlusspruefung.get())) {
            return 0;
        }
        teilnahmeRepository.sperreBenutzer(benutzerId);
        return pruefeAbschluesseGesperrt(benutzer);
    }

    // Prüft die Abschlüsse innerhalb der bereits gesperrten Benutzertransaktion.
    private int pruefeAbschluesseGesperrt(User benutzer) {
        Long benutzerId = benutzer.getId();
        List<ChallengeTeilnahme> teilnahmen = teilnahmeRepository.findGesperrtByBenutzerIdAndStatus(benutzerId, TeilnahmeStatus.AKTIV);
        if (teilnahmen.isEmpty()) return 0;

        // Lädt die Challenge-Daten gesammelt, ohne alle Challenge-Zeilen zu sperren.
        List<Long> challengeIds = teilnahmen.stream().map(t -> t.getLesechallenge().getId()).distinct().toList();
        LocalDate heute = LocalDate.now();
        Map<Long, Lesechallenge> pruefbare = new HashMap<>();
        challengeRepository.findAllById(challengeIds).stream()
                .filter(c -> !c.isGeloescht() && c.isAktiv() && !heute.isBefore(c.getStartdatum()))
                .forEach(c -> pruefbare.put(c.getId(), c));
        List<Lesechallenge> buchchallenges = pruefbare.values().stream()
                .filter(c -> c.getTyp() != ChallengeTyp.TAEGLICHE_CHALLENGE).toList();
        List<LocalDate> buchabschluesse = ladeBuchabschluesse(benutzerId, buchchallenges, heute);
        Map<LocalDate, Integer> tagessummen = ladeTagessummen(benutzerId, List.copyOf(pruefbare.values()), heute);
        Set<Long> bereitsBelohnt = null;
        int anzahl = 0;
        for (ChallengeTeilnahme teilnahme : teilnahmen) {
            Lesechallenge challenge = pruefbare.get(teilnahme.getLesechallenge().getId());
            if (teilnahme.getStatus() != TeilnahmeStatus.AKTIV || challenge == null
                    || !istZielErreicht(challenge, heute, tagessummen, buchabschluesse)) {
                continue;
            }
            if (bereitsBelohnt == null) {
                bereitsBelohnt = new HashSet<>(belohnungRepository.findeBelohnteChallengeIds(benutzerId));
            }
            if (bereitsBelohnt.add(challenge.getId())) {
                belohnungRepository.save(new ChallengeBelohnung(benutzerId, challenge,
                        challenge.getBelohnungPunkte(), challenge.getAbzeichenName(), heute));
                anzahl++;
            }
            teilnahme.setStatus(TeilnahmeStatus.ABGESCHLOSSEN);
        }
        return anzahl;
    }

    private boolean istZielErreicht(Lesechallenge challenge, LocalDate heute, Map<LocalDate, Integer> tagessummen,
                                    List<LocalDate> buchabschluesse) {
        if (challenge.getTyp() == ChallengeTyp.TAEGLICHE_CHALLENGE) {
            long tage = ChronoUnit.DAYS.between(challenge.getStartdatum(), challenge.getEnddatum()) + 1;
            return berechneTaeglicheStatistik(challenge, heute, tagessummen).erfolgreicheTage() == tage;
        }
        long gelesen = buchabschluesse.stream().filter(datum -> liegtImZeitraum(datum, challenge)).count();
        return gelesen >= challenge.getZielWert();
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
    // Anzeigezustand getrennt vom gespeicherten Teilnahmestatus.
    public String anzeigeTeilnahmeStatus(Lesechallenge challenge, TeilnahmeStatus status, LocalDate heute) {
        if (status == TeilnahmeStatus.ABGESCHLOSSEN) return "Erfolgreich abgeschlossen";
        if (status == TeilnahmeStatus.ABGEBROCHEN) return "Abgebrochen";
        if (challenge.isGeloescht()) return "Challenge gelöscht";
        if (!challenge.isAktiv()) return "Deaktiviert";
        if (challenge.getEnddatum() != null && challenge.getEnddatum().isBefore(heute)) {
            return "Nicht erfolgreich abgeschlossen";
        }
        if (status == null) return "Nicht teilgenommen";
        if (challenge.getStartdatum() != null && challenge.getStartdatum().isAfter(heute)) {
            return "Startet demnächst";
        }
        return "Aktiv";
    }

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
        LocalDate heute = LocalDate.now();
        if (!historie) {
            challengeRepository.findByAktivTrueAndGeloeschtFalseAndEnddatumGreaterThanEqual(heute)
                    .forEach(c -> challenges.put(c.getId(), c));
        }
        for (ChallengeTeilnahme t : teilnahmeRepository.findByBenutzerId(benutzerId)) {
            Lesechallenge c = t.getLesechallenge();
            status.put(c.getId(), t.getStatus());
            challenges.putIfAbsent(c.getId(), c);
            // Initialisiert auch gelöschte Challenges innerhalb der Transaktion.
            challenges.get(c.getId()).getTitel();
        }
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
        pruefeAdminBerechtigung();
        return List.copyOf(findeAdminChallengeSeite(aktiv, geloescht, Pageable.unpaged()).getContent());
    }

    // Lädt höchstens zehn Challenges der Verwaltungsgruppe direkt aus der Datenbank.
    @Transactional(readOnly = true)
    public Page<Lesechallenge> findeAdminChallenges(boolean aktiv, boolean geloescht, int seite) {
        pruefeAdminBerechtigung();
        return findeAdminChallengeSeite(aktiv, geloescht,
                PageRequest.of(Math.max(0, seite), 10, Sort.by(Sort.Direction.DESC, "id")));
    }

    // Ordnet abgelaufene Challenges der deaktivierten Gruppe zu, ohne den Aktivierungsstatus zu ändern.
    // Dadurch bleiben nachträgliche Abschlussprüfungen und Belohnungen weiterhin möglich.
    private Page<Lesechallenge> findeAdminChallengeSeite(boolean aktiv, boolean geloescht, Pageable pageable) {
        LocalDate heute = LocalDate.now();
        if (geloescht) return challengeRepository.findByGeloeschtTrue(pageable);
        if (aktiv) return challengeRepository
                .findByAktivTrueAndGeloeschtFalseAndEnddatumGreaterThanEqual(heute, pageable);
        return challengeRepository.findeDeaktivierteAdminChallenges(heute, pageable);
    }

    // Berechnet den Fortschritt einer Challenge in ganzen Prozent.
    public int berechneFortschritt(int gelesen, int ziel) {
        return ziel <= 0 ? 0 : (int) Math.min(100, (100L * gelesen) / ziel);
    }

}
