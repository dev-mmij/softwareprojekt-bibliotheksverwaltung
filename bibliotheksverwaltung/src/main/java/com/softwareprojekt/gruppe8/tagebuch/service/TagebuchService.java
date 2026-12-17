//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Comparator;
import java.util.Objects;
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
    private final LeseabschlussService leseabschlussService;

    // Initialisiert die benötigten Dienste und das Repository.
    public TagebuchService(
            TagebucheintragRepository repository,
            AuthenticatedUser authenticatedUser,
            BibliothekService bibliothekService, ChallengeService challengeService,
            BelohnungService belohnungService, LeseabschlussService leseabschlussService) {

        this.repository = repository;
        this.authenticatedUser = authenticatedUser;
        this.bibliothekService = bibliothekService;
        this.challengeService = challengeService;
        this.belohnungService = belohnungService;
        this.leseabschlussService = leseabschlussService;
    }

    // Prüft und speichert einen neuen Tagebucheintrag.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Tagebucheintrag erstelleEintrag(
            Long benutzerId, Buch buch, LocalDate datum,
            String notiz, Integer geleseneSeiten) {

        User benutzer = pruefeBenutzer(benutzerId);
        pruefeEingaben(buch, datum, notiz, geleseneSeiten);
        repository.sperreBenutzer(benutzerId);
        Bibliothekseintrag bibliothekseintrag = ladeBibliothekseintrag(benutzer, buch.getId());
        buch = bibliothekseintrag.getBuch();
        pruefeEintragsart(bibliothekseintrag, geleseneSeiten, null);
        if (geleseneSeiten > 0) {
            pruefeSeitenlimit(benutzerId, buch, geleseneSeiten, null);
        }

        Tagebucheintrag eintrag = new Tagebucheintrag(
                benutzerId, buch, datum, normalisiereNotiz(notiz), geleseneSeiten);

        return speichereEintrag(eintrag, bibliothekseintrag, geleseneSeiten > 0);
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
        Bibliothekseintrag bibliothekseintrag = ladeBibliothekseintrag(benutzer, buch.getId());
        buch = bibliothekseintrag.getBuch();
        // Ein vorhandener Eintrag bleibt seinem ursprünglichen Buch zugeordnet.
        if (!buch.getId().equals(eintrag.getBuch().getId())) {
            throw new IllegalArgumentException("Das Buch eines Eintrags darf nicht geändert werden.");
        }
        pruefeEintragsart(bibliothekseintrag, geleseneSeiten, eintrag);
        boolean lesedatenGeaendert = !Objects.equals(eintrag.getGeleseneSeiten(), geleseneSeiten)
                || (geleseneSeiten > 0 && !Objects.equals(eintrag.getDatum(), datum));
        if (geleseneSeiten > 0 && !Objects.equals(eintrag.getGeleseneSeiten(), geleseneSeiten)) {
            pruefeSeitenlimit(benutzerId, buch, geleseneSeiten, eintrag);
        }

        eintrag.setBuch(buch);
        eintrag.setDatum(datum);
        eintrag.setNotiz(normalisiereNotiz(notiz));
        eintrag.setGeleseneSeiten(geleseneSeiten);

        return speichereEintrag(eintrag, bibliothekseintrag, lesedatenGeaendert);
    }

    // Aktualisiert den abgeleiteten Fortschritt nur bei einer Änderung der Lesedaten.
    private Tagebucheintrag speichereEintrag(Tagebucheintrag eintrag, Bibliothekseintrag bibliothekseintrag,
                                             boolean lesedatenGeaendert) {
        Long benutzerId = eintrag.getBenutzerId();
        Tagebucheintrag gespeichert = repository.saveAndFlush(eintrag);
        // Reine Notizen ändern weder die Lesedaten noch das Abschlussdatum.
        if (lesedatenGeaendert) {
            korrigiereAbschlussdatum(benutzerId, bibliothekseintrag);
            challengeService.pruefeAbschluesse(benutzerId);
            belohnungService.pruefeLeseserie(benutzerId);
        }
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
        } else {
            // Bei bestehenden Lesedaten kann das Abschlussdatum erneut ermittelt werden.
            setzeAbschlussdatum(eintrag, ermittleAbschlussdatum(eintraege));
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

    // Korrigiert ein bereits gelesenes Buch nach vollständiger nachträglicher Dokumentation.
    // Teilweise dokumentierte Bücher behalten das von der Bibliothek gesetzte Abschlussdatum.
    private void korrigiereAbschlussdatum(Long benutzerId, Bibliothekseintrag eintrag) {
        Integer buchseiten = eintrag.getBuch().getSeitenzahl();
        if (eintrag.getLesestatus() != Lesestatus.GELESEN || buchseiten == null || buchseiten <= 0) return;
        List<Object[]> daten = repository.findeAbschlussdaten(benutzerId, eintrag.getBuch().getId(), LocalDate.now());
        if (daten.isEmpty()) return;
        Object[] zeile = daten.get(0);
        LocalDate datum = Buchabschluss.bestimmeDatum(eintrag.getBeendetAm(), buchseiten,
                ((Number) zeile[0]).longValue(), (LocalDate) zeile[1]);
        setzeAbschlussdatum(eintrag, datum);
    }

    // Speichert das korrigierte Datum vor der nächsten Challenge-Prüfung.
    private void setzeAbschlussdatum(Bibliothekseintrag eintrag, LocalDate datum) {
        if (datum != null && !Objects.equals(eintrag.getBeendetAm(), datum)) {
            eintrag.setBeendetAm(datum);
            repository.flush();
        }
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
        if (geleseneSeiten == null || geleseneSeiten < 0) {
            throw new IllegalArgumentException("Die Seitenzahl darf nicht negativ oder leer sein.");
        }
        if (geleseneSeiten == 0 && (notiz == null || notiz.isBlank())) {
            throw new IllegalArgumentException("Bitte eine Notiz eingeben.");
        }
        if (notiz != null && notiz.trim().length() > 2000) {
            throw new IllegalArgumentException("Die Notiz darf höchstens 2000 Zeichen enthalten.");
        }
    }

    // Erlaubt reine Notizen, verhindert aber neue Leseseiten für abgeschlossene Bücher.
    private void pruefeEintragsart(Bibliothekseintrag bibliothekseintrag, int seiten,
                                   Tagebucheintrag bisherigerEintrag) {
        boolean gelesen = bibliothekseintrag.getLesestatus() == Lesestatus.GELESEN;
        if (bisherigerEintrag == null) {
            if (gelesen && seiten != 0) {
                throw new IllegalArgumentException("Für gelesene Bücher können nur Notizen hinzugefügt werden.");
            }
            if (!gelesen && seiten == 0) {
                throw new IllegalArgumentException("Bitte eine positive Seitenzahl eingeben.");
            }
        } else if (gelesen || Objects.equals(bisherigerEintrag.getGeleseneSeiten(), 0)) {
            if (!Objects.equals(bisherigerEintrag.getGeleseneSeiten(), seiten)) {
                throw new IllegalArgumentException("Die Seitenzahl dieses Eintrags darf nicht geändert werden.");
            }
        } else if (seiten == 0) {
            throw new IllegalArgumentException("Bitte eine positive Seitenzahl eingeben.");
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
                              boolean bereitsGelesen, List<Tagebucheintrag> eintraege,
                              boolean inBibliothek) {
        public Buchdetails(Buch buch, String autoren, int geleseneSeiten, int heuteGelesen,
                           boolean bereitsGelesen, List<Tagebucheintrag> eintraege) {
            this(buch, autoren, geleseneSeiten, heuteGelesen, bereitsGelesen, eintraege, true);
        }
    }

    // Lädt Buchdetails und berechnet die Kennzahlen aus den ohnehin benötigten Einträgen.
    @Transactional(readOnly = true)
    public Buchdetails ladeBuchdetails(Long benutzerId, Long buchId) {
        User benutzer = pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);
        Bibliothekseintrag bibliothekseintrag = repository.findeEigenenBibliothekseintrag(benutzer.getId(), buchId)
                .orElse(null);
        List<Tagebucheintrag> eintraege = repository.findByBenutzerIdAndBuch_IdOrderByDatumDesc(benutzerId, buchId);
        // Eigene historische Notizen bleiben nach dem Entfernen aus der Bibliothek lesbar.
        if (bibliothekseintrag == null && eintraege.isEmpty()) {
            throw new AccessDeniedException("Dieses Buch gehört nicht zu deiner Bibliothek oder deinem Lesetagebuch.");
        }
        Buch buch = bibliothekseintrag != null ? bibliothekseintrag.getBuch() : eintraege.get(0).getBuch();
        LocalDate heute = LocalDate.now();
        int gesamt = Math.toIntExact(summiereSeiten(eintraege));
        int tagesseiten = Math.toIntExact(summiereSeiten(eintraege.stream()
                .filter(e -> heute.equals(e.getDatum())).toList()));
        return new Buchdetails(buch, formatiereAutoren(buch), gesamt, tagesseiten,
                bibliothekseintrag != null && bibliothekseintrag.getLesestatus() == Lesestatus.GELESEN,
                List.copyOf(eintraege), bibliothekseintrag != null);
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
    public record GelesenesBuch(LocalDate datum, String titel, String coverUrl, Long buchId) {
        public GelesenesBuch(LocalDate datum, String titel, String coverUrl) {
            this(datum, titel, coverUrl, null);
        }
    }

    // Lädt die abgeschlossenen Bücher des angemeldeten Benutzers für einen Zeitraum.
    @Transactional(readOnly = true)
    public List<GelesenesBuch> findeGeleseneBuecher(Long benutzerId, LocalDate start, LocalDate ende) {
        pruefeBenutzer(benutzerId);
        if (start == null || ende == null || ende.isBefore(start)) {
            throw new IllegalArgumentException("Bitte einen gültigen Zeitraum angeben.");
        }
        return leseabschlussService.findeAbschluesse(benutzerId, start, ende, LocalDate.now()).stream()
                .map(this::erstelleGelesenesBuch)
                .sorted(Comparator.comparing(GelesenesBuch::datum)
                        .thenComparing(GelesenesBuch::titel).thenComparing(GelesenesBuch::buchId)).toList();
    }

    // Verwendet die vorhandene Cover-Logik des Katalogs ohne weitere Datenbankabfrage.
    private GelesenesBuch erstelleGelesenesBuch(Buchabschluss abschluss) {
        String titel = abschluss.titel();
        return new GelesenesBuch(abschluss.datum(),
                titel == null || titel.isBlank() ? "Unbekannter Titel" : titel,
                kalenderCover(abschluss.isbn()), abschluss.buchId());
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

    // Enthält die je Buch und Tag dokumentierten Seiten für den Lesekalender.
    public record KalenderBuch(LocalDate datum, Long buchId, String titel, String coverUrl, long seiten) {}

    // Enthält die Daten einer abgeschlossenen Lektüre für das Bücherarchiv.
    public record ArchivBuch(Long buchId, String titel, String coverUrl, Integer seitenzahl,
                             LocalDate beendetAm, LocalDate begonnenAm, String autoren,
                             long eintraege, long notizen) {
        public ArchivBuch(Long buchId, String titel, String coverUrl, Integer seitenzahl, LocalDate beendetAm) {
            this(buchId, titel, coverUrl, seitenzahl, beendetAm, null, "", 0, 0);
        }
    }

    // Enthält ausschließlich eine Seite des Archivs und die Angaben zur Seitennavigation.
    public record ArchivSeite(List<ArchivBuch> buecher, int seite, int seitenanzahl, long gesamt) {}

    // Lädt die Kalenderdaten mit einer Gruppenabfrage für den ausgewählten Zeitraum.
    @Transactional(readOnly = true)
    public List<KalenderBuch> findeKalenderBuecher(Long benutzerId, LocalDate start, LocalDate ende) {
        pruefeBenutzer(benutzerId);
        if (start == null || ende == null || ende.isBefore(start)
                || ende.isAfter(start.plusYears(1).minusDays(1))) {
            throw new IllegalArgumentException("Bitte einen gültigen Kalenderzeitraum angeben.");
        }
        LocalDate heute = LocalDate.now();
        if (start.isAfter(heute)) return List.of();
        LocalDate bis = ende.isAfter(heute) ? heute : ende;
        return repository.findeKalenderBuchseiten(benutzerId, start, bis).stream()
                .map(zeile -> new KalenderBuch((LocalDate) zeile[0], (Long) zeile[1],
                        kalenderTitel(zeile[2]), kalenderCover(zeile[3]), ((Number) zeile[4]).longValue()))
                .toList();
    }

    // Lädt höchstens acht gelesene Bücher je Archivseite aus der Datenbank.
    @Transactional(readOnly = true)
    public ArchivSeite ladeArchivseite(Long benutzerId, int seite) {
        return ladeArchivseite(benutzerId, seite, "", "neu");
    }

    // Lädt die gefilterte Archivseite mit Autorennamen und eigenen Eintragszahlen.
    @Transactional(readOnly = true)
    public ArchivSeite ladeArchivseite(Long benutzerId, int seite, String suche, String sortierung) {
        pruefeBenutzer(benutzerId);
        if (seite < 0) throw new IllegalArgumentException("Ungültige Archivseite.");
        String suchtext = suche == null ? "" : suche.strip();
        String sort = "alt".equals(sortierung) || "titel".equals(sortierung) ? sortierung : "neu";
        var ergebnis = repository.findeGefilterteArchivseite(benutzerId, Lesestatus.GELESEN, suchtext, sort, PageRequest.of(seite, 8));
        // Berücksichtigt zwischenzeitlich entfernte Bücher auf der letzten Seite.
        if (seite > 0 && seite >= ergebnis.getTotalPages()) {
            seite = Math.max(0, ergebnis.getTotalPages() - 1);
            ergebnis = repository.findeGefilterteArchivseite(benutzerId, Lesestatus.GELESEN, suchtext, sort, PageRequest.of(seite, 8));
        }
        List<Long> ids = ergebnis.getContent().stream().map(zeile -> (Long) zeile[0]).toList();
        Map<Long, long[]> zahlen = new HashMap<>();
        Map<Long, String> autoren = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] zeile : repository.findeArchivEintragszahlen(benutzerId, ids)) {
                zahlen.put((Long) zeile[0], new long[]{((Number) zeile[1]).longValue(), ((Number) zeile[2]).longValue()});
            }
            for (Object[] zeile : repository.findeArchivAutoren(benutzerId, ids)) {
                autoren.merge((Long) zeile[0], (String) zeile[1], (a, b) -> a + ", " + b);
            }
        }
        List<ArchivBuch> buecher = ergebnis.getContent().stream().map(zeile -> {
            Long id = (Long) zeile[0];
            long[] anzahl = zahlen.getOrDefault(id, new long[]{0, 0});
            return new ArchivBuch(id, kalenderTitel(zeile[1]), kalenderCover(zeile[2]), (Integer) zeile[3],
                    (LocalDate) zeile[4], (LocalDate) zeile[5], autoren.getOrDefault(id, ""), anzahl[0], anzahl[1]);
        }).toList();
        return new ArchivSeite(buecher, seite, ergebnis.getTotalPages(), ergebnis.getTotalElements());
    }

    // Verwendet die bestehende ISBN-basierte Cover-Funktion des Katalogs.
    private String kalenderCover(Object isbn) {
        Buch buch = new Buch();
        buch.setIsbn((String) isbn);
        return buch.getCoverUrl();
    }

    // Liefert einen lesbaren Titel auch für unvollständige Katalogdaten.
    private String kalenderTitel(Object titel) {
        return titel instanceof String name && !name.isBlank() ? name : "Ohne Titel";
    }

}
