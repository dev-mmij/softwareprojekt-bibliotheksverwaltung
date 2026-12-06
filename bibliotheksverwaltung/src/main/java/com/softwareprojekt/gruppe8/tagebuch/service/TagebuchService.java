//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;

// Geschäftslogik für das Lesetagebuch
@Service
public class TagebuchService {

    private final TagebucheintragRepository repository;
    private final AuthenticatedUser authenticatedUser;
    private final BibliothekService bibliothekService;
    private final ChallengeService challengeService;
    private final BelohnungService belohnungService;

    // Initialisiert die benötigten Dienste und das Repository.
    public TagebuchService(
            TagebucheintragRepository repository,
            AuthenticatedUser authenticatedUser,
            BibliothekService bibliothekService, ChallengeService challengeService, BelohnungService belohnungService) {

        this.repository = repository;
        this.authenticatedUser = authenticatedUser;
        this.bibliothekService = bibliothekService;
        this.challengeService = challengeService;
        this.belohnungService = belohnungService;
    }

    // Prüft und speichert einen neuen Tagebucheintrag.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Tagebucheintrag erstelleEintrag(
            Long benutzerId, Buch buch, LocalDate datum,
            String notiz, Integer geleseneSeiten) {

        User benutzer = pruefeBenutzer(benutzerId);
        pruefeEingaben(buch, datum, notiz, geleseneSeiten);
        repository.sperreBenutzer(benutzerId);
        buch = pruefeBuchzugriff(benutzer, buch);
        pruefeSeitenlimit(benutzerId, buch, geleseneSeiten, null);

        Tagebucheintrag eintrag = new Tagebucheintrag(
                benutzerId, buch, datum, normalisiereNotiz(notiz), geleseneSeiten);

        Tagebucheintrag gespeichert = repository.saveAndFlush(eintrag);
        challengeService.pruefeAbschluesse(benutzerId);
        belohnungService.pruefeLeseserie(benutzerId);
        return gespeichert;
    }

    // Lädt alle Einträge des Benutzers.
    @Transactional(readOnly = true)
    public List<Tagebucheintrag> findeEintraege(Long benutzerId) {
        pruefeBenutzer(benutzerId);
        return repository.findByBenutzerIdOrderByDatumDesc(benutzerId);
    }

    // Lädt Einträge innerhalb eines gültigen Zeitraums.
    @Transactional(readOnly = true)
    public List<Tagebucheintrag> findeEintraegeImZeitraum(
            Long benutzerId, LocalDate startdatum, LocalDate enddatum) {

        pruefeBenutzer(benutzerId);

        if (startdatum == null || enddatum == null || enddatum.isBefore(startdatum)) {
            throw new IllegalArgumentException("Bitte einen gültigen Zeitraum angeben.");
        }

        return repository.findByBenutzerIdAndDatumBetween(
                benutzerId, startdatum, enddatum);
    }

    // Prüft und aktualisiert einen vorhandenen Eintrag.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Tagebucheintrag aktualisiereEintrag(
            Long eintragId, Long benutzerId, Buch buch,
            LocalDate datum, String notiz, Integer geleseneSeiten) {

        User benutzer = pruefeBenutzer(benutzerId);
        repository.sperreBenutzer(benutzerId);
        Tagebucheintrag eintrag = findeEigenenEintrag(eintragId, benutzerId);

        pruefeEingaben(buch, datum, notiz, geleseneSeiten);
        buch = pruefeBuchzugriff(benutzer, buch);
        pruefeSeitenlimit(benutzerId, buch, geleseneSeiten, eintrag);

        eintrag.setBuch(buch);
        eintrag.setDatum(datum);
        eintrag.setNotiz(normalisiereNotiz(notiz));
        eintrag.setGeleseneSeiten(geleseneSeiten);

        Tagebucheintrag gespeichert = repository.saveAndFlush(eintrag);
        challengeService.pruefeAbschluesse(benutzerId);
        belohnungService.pruefeLeseserie(benutzerId);
        return gespeichert;
    }

    // Löscht einen eigenen Tagebucheintrag.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void loescheEintrag(Long eintragId, Long benutzerId) {
        pruefeBenutzer(benutzerId);
        repository.sperreBenutzer(benutzerId);
        repository.delete(findeEigenenEintrag(eintragId, benutzerId));
    }

    // Lädt die Einträge zu einem bestimmten Buch.
    @Transactional(readOnly = true)
    public List<Tagebucheintrag> findeEintraegeFuerBuch(Long benutzerId, Long buchId) {
        pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);

        return List.copyOf(repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(benutzerId, buchId));
    }

    // Summiert alle gelesenen Seiten eines Buches.
    @Transactional(readOnly = true)
    public int berechneGesamtseitenFuerBuch(Long benutzerId, Long buchId) {
        pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);
        return Math.toIntExact(repository.summiereBuchseiten(benutzerId, buchId));
    }

    // Markiert ein vollständig gelesenes Buch in der eigenen Bibliothek als gelesen.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void markiereBuchAlsGelesen(Long benutzerId, Long buchId) {
        User benutzer = pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);
        repository.sperreBenutzer(benutzerId);
        Bibliothekseintrag eintrag = ladeBibliothekseintrag(benutzer, buchId);
        Integer gesamtseiten = eintrag.getBuch().getSeitenzahl();
        List<Tagebucheintrag> eintraege = repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(benutzerId, buchId);
        if (!istVollstaendigGelesen(Math.toIntExact(summiereSeiten(eintraege)), gesamtseiten)) {
            throw new IllegalStateException("Das Buch muss vollständig gelesen sein.");
        }
        if (eintrag.getLesestatus() != Lesestatus.GELESEN) {
            LocalDate abschlussdatum = ermittleAbschlussdatum(eintraege);
            // Die Bibliothek setzt zunächst das heutige Datum. Die Challenge-Prüfung
            // erfolgt erst nach dem Speichern des tatsächlichen Abschlussdatums.
            challengeService.mitZurueckgestellterAbschlusspruefung(benutzerId, () -> {
                Bibliothekseintrag gespeichert = bibliothekService.lesestatusAendern(
                        benutzer, eintrag.getId(), Lesestatus.GELESEN);
                gespeichert.setBeendetAm(abschlussdatum);
                repository.flush();
            });
        }
        // Prüft auch dann die Belohnungen, wenn die Bibliothek bereits aktualisiert wurde.
        challengeService.pruefeAbschluesse(benutzerId);
    }

    // Ermittelt den letzten positiven Lesetag eines vollständig gelesenen Buches.
    private LocalDate ermittleAbschlussdatum(List<Tagebucheintrag> eintraege) {
        LocalDate heute = LocalDate.now();
        if (eintraege.stream().anyMatch(e -> e.getGeleseneSeiten() != null
                && e.getGeleseneSeiten() > 0 && (e.getDatum() == null || e.getDatum().isAfter(heute)))) {
            throw new IllegalStateException("Kein gültiges Abschlussdatum vorhanden.");
        }
        return eintraege.stream()
                .filter(e -> e.getGeleseneSeiten() != null && e.getGeleseneSeiten() > 0)
                .map(Tagebucheintrag::getDatum)
                .max(LocalDate::compareTo)
                .orElseThrow(() -> new IllegalStateException("Kein gültiges Abschlussdatum vorhanden."));
    }

    // Berechnet die heute gelesenen Seiten aller Bücher.
    @Transactional(readOnly = true)
    public int berechneTagesseiten(Long benutzerId) {
        pruefeBenutzer(benutzerId);
        return Math.toIntExact(repository.summiereTagesseiten(benutzerId, LocalDate.now()));
    }

    // Berechnet die heute gelesenen Seiten eines Buches.
    @Transactional(readOnly = true)
    public int berechneTagesseitenFuerBuch(Long benutzerId, Long buchId) {
        pruefeBuchId(buchId);
        LocalDate heute = LocalDate.now();

        pruefeBenutzer(benutzerId);
        return Math.toIntExact(repository.summiereBuchseitenAmTag(benutzerId, buchId, heute));
    }

    // Prüft den Zugriff auf persönliche Daten auch für andere Dienste.
    public void pruefeZugriff(Long benutzerId) {
        pruefeBenutzer(benutzerId);
    }

    // Prüft die Identität des angemeldeten Benutzers.
    private User pruefeBenutzer(Long benutzerId) {
        if (benutzerId == null || benutzerId <= 0) {
            throw new IllegalArgumentException(
                    "Eine gültige Benutzer-ID ist erforderlich.");
        }

        User benutzer = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException(
                        "Bitte melde dich zuerst an."));

        if (!benutzerId.equals(benutzer.getId())) {
            throw new AccessDeniedException(
                    "Zugriff auf fremde Tagebucheinträge verweigert.");
        }
        return benutzer;
    }

    // Prüft die Zugehörigkeit des Buches zur Bibliothek.
    private Buch pruefeBuchzugriff(User benutzer, Buch buch) {
        // Verwendet die aktuelle Buchlänge aus der eigenen Bibliothek.
        return ladeBibliothekseintrag(benutzer, buch.getId()).getBuch();
    }

    // Lädt einen Eintrag und prüft seinen Eigentümer.
    private Tagebucheintrag findeEigenenEintrag(Long eintragId, Long benutzerId) {
        if (eintragId == null || eintragId <= 0) {
            throw new IllegalArgumentException("Eine gültige Eintrag-ID ist erforderlich.");
        }

        Tagebucheintrag eintrag = repository.findById(eintragId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tagebucheintrag wurde nicht gefunden."));

        if (!benutzerId.equals(eintrag.getBenutzerId())) {
            throw new AccessDeniedException("Dieser Tagebucheintrag gehört einem anderen Benutzer.");
        }

        return eintrag;
    }

    // Validiert Buch, Datum, Notiz und Seitenzahl.
    private void pruefeEingaben(Buch buch, LocalDate datum,
                                String notiz, Integer geleseneSeiten) {
        if (buch == null || buch.getId() == null || buch.getId() <= 0) {
            throw new IllegalArgumentException("Ein gültiges Buch muss ausgewählt werden.");
        }
        if (datum == null || datum.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Bitte ein gültiges Datum eingeben.");
        }
        if (geleseneSeiten == null || geleseneSeiten <= 0) {
            throw new IllegalArgumentException("Die gelesenen Seiten müssen größer als null sein.");
        }
        if (notiz != null && notiz.trim().length() > 2000) {
            throw new IllegalArgumentException("Die Notiz darf höchstens 2000 Zeichen enthalten.");
        }
    }

    // Verhindert das Überschreiten der Buchlänge.
    private void pruefeSeitenlimit(Long benutzerId, Buch buch, int neueSeiten,
                                   Tagebucheintrag bisherigerEintrag) {
        Integer buchseiten = buch.getSeitenzahl();
        if (buchseiten == null || buchseiten <= 0) {
            return;
        }

        long bisher = repository.summiereBuchseiten(benutzerId, buch.getId());

        // Beim Bearbeiten den bisherigen Wert nur für dasselbe Buch abziehen
        if (bisherigerEintrag != null && bisherigerEintrag.getBuch() != null
                && buch.getId().equals(bisherigerEintrag.getBuch().getId())) {
            bisher -= bisherigerEintrag.getGeleseneSeiten() == null
                    ? 0 : bisherigerEintrag.getGeleseneSeiten();
        }

        if (bisher + neueSeiten > buchseiten) {
            throw new IllegalArgumentException(
                    "Die Summe der gelesenen Seiten überschreitet die Buchlänge.");
        }
    }

    // Prüft die Gültigkeit der Buch-ID.
    private void pruefeBuchId(Long buchId) {
        if (buchId == null || buchId <= 0) {
            throw new IllegalArgumentException("Eine gültige Buch-ID ist erforderlich.");
        }
    }

    // Summiert die Seiten aller übergebenen Einträge.
    private long summiereSeiten(List<Tagebucheintrag> eintraege) {
        return eintraege.stream()
                .mapToLong(eintrag -> eintrag.getGeleseneSeiten() == null
                        ? 0 : eintrag.getGeleseneSeiten())
                .sum();
    }

    // Entfernt überflüssige Leerzeichen aus der Notiz.
    private String normalisiereNotiz(String notiz) {
        return notiz == null ? null : notiz.trim();
    }
    // Lädt die Autorennamen innerhalb einer Transaktion.
    @Transactional(readOnly = true)
    public String ermittleAutoren(Long benutzerId, Long buchId) {
        User benutzer = pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);
        Buch buch = ladeBibliothekseintrag(benutzer, buchId).getBuch();
        return formatiereAutoren(buch);
    }

    // Formatiert die Autorennamen des bereits geladenen Buches.
    private String formatiereAutoren(Buch buch) {
        String autoren = buch.getAutoren().stream()
                .map(Autor::getName)
                .filter(name -> name != null && !name.isBlank())
                .sorted()
                .collect(Collectors.joining(", "));
        return autoren.isBlank() ? "Unbekannt" : autoren;
    }

    // Lädt einen Bibliothekseintrag des angemeldeten Benutzers.
    private Bibliothekseintrag ladeBibliothekseintrag(User benutzer, Long buchId) {
        pruefeBuchId(buchId);
        return repository.findeEigenenBibliothekseintrag(benutzer.getId(), buchId)
                .orElseThrow(() -> new AccessDeniedException(
                        "Dieses Buch gehört nicht zu deiner Bibliothek."));
    }

    // Lädt ein Buch aus der eigenen Bibliothek.
    @Transactional(readOnly = true)
    public Buch ermittleEigenesBuch(Long benutzerId, Long buchId) {
        return ladeBibliothekseintrag(pruefeBenutzer(benutzerId), buchId).getBuch();
    }

    // Lädt gültige Bücher, die gerade gelesen werden.
    @Transactional(readOnly = true)
    public List<Bibliothekseintrag> findeAktuelleBuecher(Long benutzerId) {
        return findeAktuelleBuecher(pruefeBenutzer(benutzerId));
    }

    // Filtert die aktive Lektüre des geprüften Benutzers.
    private List<Bibliothekseintrag> findeAktuelleBuecher(User benutzer) {
        return repository.findeBibliothekseintraege(benutzer.getId(), Lesestatus.LESE_ICH_GERADE).stream()
                .filter(e -> e.getBuch() != null && e.getBuch().getId() != null)
                .toList();
    }

    // Enthält die aktiven Bücher und alle für die Übersicht benötigten Seitenzahlen.
    public record TagebuchUebersicht(List<Bibliothekseintrag> buecher,
                                     Map<Long, Integer> seitenProBuch, int heuteGesamt) {}

    // Lädt die Übersicht mit einer Gruppenabfrage statt einer Abfrage je Buch.
    @Transactional(readOnly = true)
    public TagebuchUebersicht ladeUebersicht(Long benutzerId) {
        User benutzer = pruefeBenutzer(benutzerId);
        List<Bibliothekseintrag> buecher = findeAktuelleBuecher(benutzer);
        Map<Long, Integer> seiten = new HashMap<>();
        if (!buecher.isEmpty()) {
            List<Long> buchIds = buecher.stream().map(e -> e.getBuch().getId()).distinct().toList();
            for (Object[] zeile : repository.findeBuchsummen(benutzerId, buchIds)) {
                seiten.put((Long) zeile[0], Math.toIntExact(((Number) zeile[1]).longValue()));
            }
        }
        return new TagebuchUebersicht(List.copyOf(buecher), Map.copyOf(seiten),
                Math.toIntExact(repository.summiereTagesseiten(benutzerId, LocalDate.now())));
    }

    // Enthält alle Daten der Buchdetailansicht einschließlich der eigenen Einträge.
    public record Buchdetails(Buch buch, String autoren, int geleseneSeiten, int heuteGelesen,
                              boolean bereitsGelesen, List<Tagebucheintrag> eintraege) {}

    // Lädt Buchdetails und berechnet die Kennzahlen aus den ohnehin benötigten Einträgen.
    @Transactional(readOnly = true)
    public Buchdetails ladeBuchdetails(Long benutzerId, Long buchId) {
        User benutzer = pruefeBenutzer(benutzerId);
        Bibliothekseintrag bibliothekseintrag = ladeBibliothekseintrag(benutzer, buchId);
        Buch buch = bibliothekseintrag.getBuch();
        List<Tagebucheintrag> eintraege = repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(benutzerId, buchId);
        LocalDate heute = LocalDate.now();
        int gesamt = Math.toIntExact(summiereSeiten(eintraege));
        int tagesseiten = Math.toIntExact(summiereSeiten(eintraege.stream()
                .filter(e -> heute.equals(e.getDatum())).toList()));
        return new Buchdetails(buch, formatiereAutoren(buch), gesamt, tagesseiten,
                bibliothekseintrag.getLesestatus() == Lesestatus.GELESEN, List.copyOf(eintraege));
    }

    // Ermittelt die positiven Tagessummen für die persönliche Lesestatistik.
    @Transactional(readOnly = true)
    public Map<LocalDate, Integer> findeTagessummen(Long benutzerId, LocalDate start, LocalDate ende) {
        pruefeBenutzer(benutzerId);
        if (start == null || ende == null || ende.isBefore(start)) {
            throw new IllegalArgumentException("Bitte einen gültigen Zeitraum angeben.");
        }
        Map<LocalDate, Integer> summen = new HashMap<>();
        for (Object[] zeile : repository.findeTagessummen(benutzerId, start, ende)) {
            summen.put((LocalDate) zeile[0], Math.toIntExact(((Number) zeile[1]).longValue()));
        }
        return Map.copyOf(summen);
    }

    // Enthält die für den Kalender benötigten Daten eines abgeschlossenen Buches.
    public record GelesenesBuch(LocalDate datum, String titel, String coverUrl) {}

    // Lädt die abgeschlossenen Bücher des angemeldeten Benutzers für einen Zeitraum.
    @Transactional(readOnly = true)
    public List<GelesenesBuch> findeGeleseneBuecher(Long benutzerId, LocalDate start, LocalDate ende) {
        pruefeBenutzer(benutzerId);
        if (start == null || ende == null || ende.isBefore(start)) {
            throw new IllegalArgumentException("Bitte einen gültigen Zeitraum angeben.");
        }
        LocalDate heute = LocalDate.now();
        if (start.isAfter(heute)) return List.of();
        LocalDate letztesDatum = ende.isAfter(heute) ? heute : ende;
        return repository.findeGeleseneBuecherImZeitraum(benutzerId, Lesestatus.GELESEN, start, letztesDatum)
                .stream().map(this::erstelleGelesenesBuch)
                .toList();
    }

    // Verwendet die vorhandene Cover-Logik des Katalogs ohne weitere Datenbankabfrage.
    private GelesenesBuch erstelleGelesenesBuch(Object[] zeile) {
        Buch buch = new Buch();
        buch.setIsbn((String) zeile[2]);
        String titel = zeile[1] instanceof String name && !name.isBlank() ? name : "Unbekannter Titel";
        return new GelesenesBuch((LocalDate) zeile[0], titel, buch.getCoverUrl());
    }

    // Prüft den Lesestatus eines eigenen Buches.
    @Transactional(readOnly = true)
    public boolean istBereitsGelesen(Long benutzerId, Long buchId) {
        return ladeBibliothekseintrag(pruefeBenutzer(benutzerId), buchId)
                .getLesestatus() == Lesestatus.GELESEN;
    }

    // Berechnet den Lesefortschritt in Prozent.
    public double berechneLesefortschritt(int gelesen, Integer gesamt) {
        return gesamt == null || gesamt <= 0 ? 0 : Math.min(100.0, 100.0 * gelesen / gesamt);
    }

    // Berechnet die verbleibenden Seiten.
    public int berechneRestseiten(int gelesen, int gesamt) {
        return Math.max(0, gesamt - gelesen);
    }

    // Prüft, ob die gesamte Buchlänge gelesen wurde.
    public boolean istVollstaendigGelesen(int gelesen, Integer gesamt) {
        return gesamt != null && gesamt > 0 && gelesen == gesamt;
    }

}
