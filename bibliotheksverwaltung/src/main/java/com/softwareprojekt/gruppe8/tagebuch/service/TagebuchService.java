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

import java.time.LocalDate;
import java.util.List;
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
    @Transactional
    public Tagebucheintrag erstelleEintrag(
            Long benutzerId, Buch buch, LocalDate datum,
            String notiz, Integer geleseneSeiten) {

        User benutzer = pruefeBenutzer(benutzerId);
        pruefeEingaben(buch, datum, notiz, geleseneSeiten);
        pruefeBuchzugriff(benutzer, buch);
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
    @Transactional
    public Tagebucheintrag aktualisiereEintrag(
            Long eintragId, Long benutzerId, Buch buch,
            LocalDate datum, String notiz, Integer geleseneSeiten) {

        User benutzer = pruefeBenutzer(benutzerId);
        Tagebucheintrag eintrag = findeEigenenEintrag(eintragId, benutzerId);

        pruefeEingaben(buch, datum, notiz, geleseneSeiten);
        pruefeBuchzugriff(benutzer, buch);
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
    @Transactional
    public void loescheEintrag(Long eintragId, Long benutzerId) {
        pruefeBenutzer(benutzerId);
        repository.delete(findeEigenenEintrag(eintragId, benutzerId));
    }

    // Lädt die Einträge zu einem bestimmten Buch.
    @Transactional(readOnly = true)
    public List<Tagebucheintrag> findeEintraegeFuerBuch(Long benutzerId, Long buchId) {
        pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);

        return repository.findByBenutzerIdOrderByDatumDesc(benutzerId)
                .stream()
                .filter(eintrag -> eintrag.getBuch() != null
                        && buchId.equals(eintrag.getBuch().getId()))
                .toList();
    }

    // Summiert alle gelesenen Seiten eines Buches.
    @Transactional(readOnly = true)
    public int berechneGesamtseitenFuerBuch(Long benutzerId, Long buchId) {
        return Math.toIntExact(summiereSeiten(
                findeEintraegeFuerBuch(benutzerId, buchId)));
    }

    // Markiert ein vollständig gelesenes Buch in der eigenen Bibliothek als gelesen.
    @Transactional
    public void markiereBuchAlsGelesen(Long benutzerId, Long buchId) {
        User benutzer = pruefeBenutzer(benutzerId);
        pruefeBuchId(buchId);
        Bibliothekseintrag eintrag = ladeBibliothekseintrag(benutzer, buchId);
        Integer gesamtseiten = eintrag.getBuch().getSeitenzahl();
        if (!istVollstaendigGelesen(berechneGesamtseitenFuerBuch(benutzerId, buchId), gesamtseiten)) {
            throw new IllegalStateException("Das Buch muss vollständig gelesen sein.");
        }
        if (eintrag.getLesestatus() != Lesestatus.GELESEN) {
            bibliothekService.lesestatusAendern(benutzer, eintrag.getId(), Lesestatus.GELESEN);
        }
        // Prüft auch dann die Belohnungen, wenn die Bibliothek bereits aktualisiert wurde.
        challengeService.pruefeAbschluesse(benutzerId);
    }

    // Berechnet die heute gelesenen Seiten aller Bücher.
    @Transactional(readOnly = true)
    public int berechneTagesseiten(Long benutzerId) {
        LocalDate heute = LocalDate.now();
        return Math.toIntExact(summiereSeiten(
                findeEintraegeImZeitraum(benutzerId, heute, heute)));
    }

    // Berechnet die heute gelesenen Seiten eines Buches.
    @Transactional(readOnly = true)
    public int berechneTagesseitenFuerBuch(Long benutzerId, Long buchId) {
        pruefeBuchId(buchId);
        LocalDate heute = LocalDate.now();

        List<Tagebucheintrag> eintraege = findeEintraegeImZeitraum(
                benutzerId, heute, heute);

        return Math.toIntExact(summiereSeiten(eintraege.stream()
                .filter(eintrag -> eintrag.getBuch() != null
                        && buchId.equals(eintrag.getBuch().getId()))
                .toList()));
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
    private void pruefeBuchzugriff(User benutzer, Buch buch) {
        if (!bibliothekService.istInBibliothek(benutzer, buch)) {
            throw new AccessDeniedException("Dieses Buch gehört nicht zu deiner Bibliothek.");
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

        long bisher = summiereSeiten(findeEintraegeFuerBuch(
                benutzerId, buch.getId()));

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
        return bibliothekService.getBibliothek(benutzer).stream()
                .filter(e -> e.getBuch() != null && buchId.equals(e.getBuch().getId()))
                .findFirst()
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
        return bibliothekService.getBibliothek(pruefeBenutzer(benutzerId)).stream()
                .filter(e -> e.getLesestatus() == Lesestatus.LESE_ICH_GERADE)
                .filter(e -> e.getBuch() != null && e.getBuch().getId() != null)
                .toList();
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
