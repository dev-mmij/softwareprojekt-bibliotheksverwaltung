//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.*;
import com.softwareprojekt.gruppe8.tagebuch.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FreundeChallengeService {
    private final FreundeChallengeRepository challenges;
    private final FreundeChallengeTeilnahmeRepository teilnahmen;
    private final FreundschaftService freundschaften;
    private final BuchRepository buecher;
    private final UserRepository benutzer;
    private final AuthenticatedUser authenticatedUser;

    public FreundeChallengeService(FreundeChallengeRepository challenges, FreundeChallengeTeilnahmeRepository teilnahmen,
                                   FreundschaftService freundschaften, BuchRepository buecher, UserRepository benutzer, AuthenticatedUser authenticatedUser) {
        this.challenges = challenges;
        this.teilnahmen = teilnahmen;
        this.freundschaften = freundschaften;
        this.buecher = buecher;
        this.benutzer = benutzer;
        this.authenticatedUser = authenticatedUser;
    }

    public record Freund(Long id, String name) {}
    public record BuchAuswahl(Long id, String titel, String isbn) {}
    public record Anzeige(Long id, String titel, String beschreibung, FreundeChallengeTyp typ, String buchTitel,
                          int ziel, LocalDate start, LocalDate ende, boolean beendet, boolean ersteller,
                          FreundeTeilnahmeStatus status, Fortschritt eigenerFortschritt) {}
    public record Fortschritt(String name, long wert, long buchseiten, boolean zielErreicht,
                              int prozent, Integer buchSeitenzahl) {}

    // Prüft auch bei alten UI-Ereignissen den tatsächlich angemeldeten Benutzer.
    private User pruefeBenutzer(Long erwartet) {
        User aktuell = authenticatedUser.get().orElseThrow(() -> new AccessDeniedException("Bitte melde dich an."));
        if (!Objects.equals(aktuell.getId(), erwartet)) throw new AccessDeniedException("Benutzer gewechselt. Bitte aktualisieren.");
        return aktuell;
    }

    // Liefert ausschließlich bestätigte Freunde, ohne private Profil- oder Nachrichtendaten.
    @Transactional(readOnly = true)
    public List<Freund> findeFreunde(Long id) {
        return freundeVon(pruefeBenutzer(id));
    }

    private List<Freund> freundeVon(User user) {
        return freundschaften.findeFreunde(user).stream().map(f -> Objects.equals(f.getNutzer1().getId(), user.getId())
                        ? f.getNutzer2() : f.getNutzer1())
                .map(f -> new Freund(f.getId(), profilAnzeigename(f)))
                .distinct().sorted(Comparator.comparing(Freund::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    private String profilAnzeigename(User user) {
        if (user.getProfil() == null
                || user.getProfil().getAnzeigename() == null
                || user.getProfil().getAnzeigename().isBlank()) {
            return "Nutzer";
        }
        return user.getProfil().getAnzeigename();
    }

    // Beschränkt die Suche im bestehenden Katalog auf 30 Treffer.
    @Transactional(readOnly = true)
    public List<BuchAuswahl> sucheBuecher(Long id, String text) {
        pruefeBenutzer(id);
        if (text == null || text.trim().length() < 2) return List.of();
        return teilnahmen.sucheBuecher(text.trim(), PageRequest.of(0, 30)).stream()
                .map(r -> new BuchAuswahl((Long) r[0], (String) r[1], (String) r[2])).toList();
    }

    // Erstellt Challenge und Einladungen atomar, ausschließlich für bestätigte Freunde.
    @Transactional
    public void erstellen(Long id, String titel, String beschreibung, FreundeChallengeTyp typ, Long buchId,
                          Integer ziel, LocalDate start, LocalDate ende, Set<Long> einladungen) {
        User user = pruefeBenutzer(id);
        LocalDate heute = LocalDate.now();
        if (titel == null || titel.isBlank() || titel.trim().length() > 120 || typ == null
                || (beschreibung != null && beschreibung.length() > 1000))
            throw new IllegalArgumentException("Bitte gib einen gültigen Titel, Typ und Beschreibung an.");
        if (start == null || ende == null || start.isBefore(heute) || ende.isBefore(start)
                || ende.isAfter(start.plusDays(365)) || start.isAfter(heute.plusYears(1)))
            throw new IllegalArgumentException("Bitte wähle einen gültigen Zeitraum (maximal 366 Tage).");
        if (einladungen == null || einladungen.isEmpty() || einladungen.size() > 9 || einladungen.contains(id))
            throw new IllegalArgumentException("Bitte wähle 1 bis 9 Freunde aus.");
        Set<Long> freunde = freundeVon(user).stream().map(Freund::id).collect(Collectors.toSet());
        if (!freunde.containsAll(einladungen)) throw new AccessDeniedException("Nur bestätigte Freunde können eingeladen werden.");
        String buchTitel = null;
        if (typ == FreundeChallengeTyp.BUCH) {
            if (buchId == null) throw new IllegalArgumentException("Bitte wähle ein Buch aus.");
            buchTitel = buecher.findById(buchId).orElseThrow(() -> new IllegalArgumentException("Buch nicht gefunden.")).getTitel();
            ziel = 1;
        } else {
            buchId = null;
            if (ziel == null || ziel < 1 || ziel > (typ == FreundeChallengeTyp.SEITEN ? 100000 : 1000))
                throw new IllegalArgumentException("Bitte gib einen gültigen Zielwert an.");
        }
        challenges.sperreErsteller(id);
        if (challenges.countByErstellerIdAndBeendetFalseAndEnddatumGreaterThanEqual(id, heute) >= 5)
            throw new IllegalStateException("Du kannst maximal 5 offene Challenges erstellen.");
        FreundeChallenge challenge = challenges.save(new FreundeChallenge(id, titel.trim(), beschreibung == null ? "" : beschreibung.trim(),
                typ, buchId, buchTitel, ziel, start, ende));
        List<FreundeChallengeTeilnahme> neu = new ArrayList<>();
        neu.add(new FreundeChallengeTeilnahme(challenge, id, true, heute));
        for (Long freund : einladungen) neu.add(new FreundeChallengeTeilnahme(challenge, freund, false, heute));
        teilnahmen.saveAll(neu);
    }

    // Lädt eine Seite persönlicher Challenges (inklusive Einladungen und Archiv).
    @Transactional(readOnly = true)
    public Page<Anzeige> findeSeite(Long id, int modus, int seite) {
        User user = pruefeBenutzer(id);
        if (modus < 0 || modus > 2 || seite < 0) throw new IllegalArgumentException("Ungültige Seite.");
        LocalDate heute = LocalDate.now();
        return teilnahmen.findeSeite(id, modus, heute, FreundeTeilnahmeStatus.ANGENOMMEN,
                        FreundeTeilnahmeStatus.EINGELADEN, PageRequest.of(seite, 6))
                .map(t -> anzeige(t, user, modus == 0, heute));
    }

    // Lädt auf der aktiven Seite nur den eigenen Fortschritt; Freundesdaten erst im Dialog.
    private Anzeige anzeige(FreundeChallengeTeilnahme t, User user, boolean mitFortschritt, LocalDate heute) {
        FreundeChallenge c = t.getChallenge();
        Fortschritt eigener = null;
        if (mitFortschritt && t.getStatus() == FreundeTeilnahmeStatus.ANGENOMMEN) {
            eigener = berechneFortschritte(c, List.of(t), Map.of(user.getId(), profilAnzeigename(user)), heute)
                    .get(0);
        }
        return new Anzeige(c.getId(), c.getTitel(), c.getBeschreibung(), c.getTyp(), c.getBuchTitel(), c.getZielwert(),
                c.getStartdatum(), c.getEnddatum(), c.isBeendet(), Objects.equals(c.getErstellerId(), user.getId()),
                t.getStatus(), eigener);
    }

    private FreundeChallengeTeilnahme eigeneTeilnahme(Long id, Long challengeId) {
        return teilnahmen.findByChallenge_IdAndBenutzerId(challengeId, id)
                .orElseThrow(() -> new AccessDeniedException("Challenge nicht verfügbar."));
    }

    // Verhindert Änderungen nach dem Ende und serialisiert parallele Antworten.
    private FreundeChallenge sperreOffeneChallenge(Long id, Long challengeId) {
        FreundeChallenge c = challenges.findeGesperrt(challengeId, id)
                .orElseThrow(() -> new AccessDeniedException("Challenge nicht verfügbar."));
        if (c.isBeendet() || c.getEnddatum().isBefore(LocalDate.now())) throw new IllegalStateException("Die Challenge ist beendet.");
        return c;
    }

    @Transactional
    public void antworten(Long id, Long challengeId, boolean annehmen) {
        User user = pruefeBenutzer(id);
        FreundeChallenge c = sperreOffeneChallenge(id, challengeId);
        FreundeChallengeTeilnahme t = eigeneTeilnahme(id, challengeId);
        if (t.getStatus() != FreundeTeilnahmeStatus.EINGELADEN) throw new IllegalStateException("Einladung ist nicht mehr offen.");
        if (annehmen && freundeVon(user).stream().noneMatch(f -> Objects.equals(f.id(), c.getErstellerId())))
            throw new AccessDeniedException("Die Freundschaft besteht nicht mehr.");
        t.antworten(annehmen, LocalDate.now());
    }

    @Transactional
    public void austreten(Long id, Long challengeId) {
        pruefeBenutzer(id);
        FreundeChallenge c = sperreOffeneChallenge(id, challengeId);
        FreundeChallengeTeilnahme t = eigeneTeilnahme(id, challengeId);
        if (Objects.equals(c.getErstellerId(), id) || t.getStatus() != FreundeTeilnahmeStatus.ANGENOMMEN)
            throw new IllegalStateException("Teilnahme kann nicht beendet werden.");
        t.austreten();
    }

    @Transactional
    public void beenden(Long id, Long challengeId) {
        pruefeBenutzer(id);
        FreundeChallenge c = sperreOffeneChallenge(id, challengeId);
        if (!Objects.equals(c.getErstellerId(), id)) throw new AccessDeniedException("Nur der Ersteller darf die Challenge beenden.");
        c.beenden(LocalDate.now());
    }

    // Berechnet ausschließlich aggregierten Fortschritt bestätigter Teilnehmer auf Anfrage.
    @Transactional(readOnly = true)
    public List<Fortschritt> findeFortschritt(Long id, Long challengeId) {
        pruefeBenutzer(id);
        FreundeChallengeTeilnahme eigen = eigeneTeilnahme(id, challengeId);
        if (eigen.getStatus() != FreundeTeilnahmeStatus.ANGENOMMEN) throw new AccessDeniedException("Nur Teilnehmer sehen den Fortschritt.");
        FreundeChallenge c = eigen.getChallenge();
        List<FreundeChallengeTeilnahme> mitglieder = teilnahmen.findByChallenge_IdAndStatus(challengeId, FreundeTeilnahmeStatus.ANGENOMMEN);
        List<Long> ids = mitglieder.stream().map(FreundeChallengeTeilnahme::getBenutzerId).toList();
        if (ids.isEmpty()) return List.of();
        Map<Long, String> namen = benutzer.findAllById(ids).stream().collect(Collectors.toMap(User::getId, this::profilAnzeigename));
        return berechneFortschritte(c, mitglieder, namen, LocalDate.now());
    }

    // Gemeinsame Berechnung für die eigene Karte und den Teilnehmerdialog.
    private List<Fortschritt> berechneFortschritte(FreundeChallenge c, List<FreundeChallengeTeilnahme> mitglieder,
                                                   Map<Long, String> namen, LocalDate heute) {
        List<Long> ids = mitglieder.stream().map(FreundeChallengeTeilnahme::getBenutzerId).toList();
        if (ids.isEmpty()) return List.of();
        Map<Long, LocalDate> startdaten = mitglieder.stream().collect(Collectors.toMap(FreundeChallengeTeilnahme::getBenutzerId,
                t -> t.getBeigetretenAm().isAfter(c.getStartdatum()) ? t.getBeigetretenAm() : c.getStartdatum()));
        LocalDate ende = c.getEnddatum().isBefore(heute) ? c.getEnddatum() : heute;
        if (c.getBeendetAm() != null && c.getBeendetAm().isBefore(ende)) ende = c.getBeendetAm();
        Map<Long, Long> seiten = new HashMap<>(), abschluesse = new HashMap<>();
        if (!ende.isBefore(c.getStartdatum())) {
            if (c.getTyp() != FreundeChallengeTyp.BUECHER) {
                for (Object[] r : teilnahmen.findeSeitensummen(ids, c.getStartdatum(), ende, c.getBuchId())) {
                    Long uid = (Long) r[0];
                    if (liegtImZeitraum((LocalDate) r[1], startdaten.get(uid), ende)) seiten.merge(uid, ((Number) r[2]).longValue(), Long::sum);
                }
            }
            if (c.getTyp() != FreundeChallengeTyp.SEITEN) {
                for (Object[] r : teilnahmen.findeBuchabschluesse(ids, c.getStartdatum(), ende, heute, c.getBuchId(), Lesestatus.GELESEN)) {
                    Long uid = (Long) r[0];
                    LocalDate datum = waehleAbschlussdatum((LocalDate) r[2], (Number) r[3], (Number) r[4], (LocalDate) r[5]);
                    if (liegtImZeitraum(datum, startdaten.get(uid), ende)) abschluesse.merge(uid, 1L, Long::sum);
                }
            }
        }
        // Die Seitenzahl wird pro Buch-Challenge nur einmal geladen, nicht pro Teilnehmer.
        Integer buchSeitenzahl = c.getTyp() == FreundeChallengeTyp.BUCH && c.getBuchId() != null
                ? buecher.findById(c.getBuchId()).map(b -> b.getSeitenzahl()).filter(n -> n > 0).orElse(null)
                : null;
        return ids.stream().map(uid -> {
            long wert = (c.getTyp() == FreundeChallengeTyp.SEITEN ? seiten : abschluesse).getOrDefault(uid, 0L);
            long gelesen = seiten.getOrDefault(uid, 0L);
            boolean erreicht = wert >= c.getZielwert();
            int prozent = berechneProzent(c.getTyp(), wert, gelesen, c.getZielwert(), buchSeitenzahl, erreicht);
            return new Fortschritt(namen.getOrDefault(uid, "Ehemaliger Benutzer"), wert, gelesen, erreicht,
                    prozent, buchSeitenzahl);
        }).sorted(Comparator.comparing(Fortschritt::name, String.CASE_INSENSITIVE_ORDER)).toList();
    }

    // Nutzt Buchseiten als Teilfortschritt; 100 Prozent bleiben dem erreichten Ziel vorbehalten.
    static int berechneProzent(FreundeChallengeTyp typ, long wert, long buchseiten,
                               int ziel, Integer buchSeitenzahl, boolean erreicht) {
        if (erreicht) return 100;
        long zaehler = typ == FreundeChallengeTyp.BUCH ? buchseiten : wert;
        int nenner = typ == FreundeChallengeTyp.BUCH ? (buchSeitenzahl == null ? 0 : buchSeitenzahl) : ziel;
        if (nenner <= 0 || zaehler <= 0) return 0;
        return (int) Math.min(99, Math.floor(100.0 * zaehler / nenner));
    }

    // Nutzt bei vollständiger Dokumentation das tatsächliche Lesedatum statt des Bibliotheksdatums.
    static LocalDate waehleAbschlussdatum(LocalDate bibliotheksdatum, Number buchseiten, Number dokumentiert, LocalDate letzterLesetag) {
        if (buchseiten != null && buchseiten.longValue() > 0 && dokumentiert != null
                && buchseiten.longValue() == dokumentiert.longValue() && letzterLesetag != null) return letzterLesetag;
        return bibliotheksdatum;
    }

    // Prüft den persönlichen Teilnahmezeitraum einschließlich beider Grenzen.
    static boolean liegtImZeitraum(LocalDate datum, LocalDate start, LocalDate ende) {
        return datum != null && !datum.isBefore(start) && !datum.isAfter(ende);
    }
}