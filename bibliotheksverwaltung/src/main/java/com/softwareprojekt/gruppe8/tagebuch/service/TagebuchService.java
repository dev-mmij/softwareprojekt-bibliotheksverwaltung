package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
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

// Geschäftslogik für das Lesetagebuch
@Service
public class TagebuchService {

    private final TagebucheintragRepository repository;
    private final AuthenticatedUser authenticatedUser;
    private final BibliothekseintragRepository bibliothekRepository;

    // KONSTRUKTOR

    public TagebuchService(
            TagebucheintragRepository repository,
            AuthenticatedUser authenticatedUser,
            BibliothekseintragRepository bibliothekRepository) {

        this.repository = repository;
        this.authenticatedUser = authenticatedUser;
        this.bibliothekRepository = bibliothekRepository;
    }

    // NEUEN TAGEBUCHEINTRAG ERSTELLEN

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

        return repository.save(eintrag);
    }

    // ALLE EINTRÄGE EINES BENUTZERS

    @Transactional(readOnly = true)
    public List<Tagebucheintrag> findeEintraege(Long benutzerId) {
        pruefeBenutzer(benutzerId);
        return repository.findByBenutzerIdOrderByDatumDesc(benutzerId);
    }

    // EINTRÄGE IN EINEM ZEITRAUM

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

    // TAGEBUCHEINTRAG AKTUALISIEREN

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

        return repository.save(eintrag);
    }

    // TAGEBUCHEINTRAG LÖSCHEN

    @Transactional
    public void loescheEintrag(Long eintragId, Long benutzerId) {
        pruefeBenutzer(benutzerId);
        repository.delete(findeEigenenEintrag(eintragId, benutzerId));
    }

    // EINTRÄGE FÜR EIN BESTIMMTES BUCH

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

    // GESAMTSEITEN FÜR EIN BUCH

    @Transactional(readOnly = true)
    public int berechneGesamtseitenFuerBuch(Long benutzerId, Long buchId) {
        return Math.toIntExact(summiereSeiten(
                findeEintraegeFuerBuch(benutzerId, buchId)));
    }

    // HEUTE GELESENE SEITEN FÜR ALLE BÜCHER

    @Transactional(readOnly = true)
    public int berechneTagesseiten(Long benutzerId) {
        LocalDate heute = LocalDate.now();
        return Math.toIntExact(summiereSeiten(
                findeEintraegeImZeitraum(benutzerId, heute, heute)));
    }

    // HEUTE GELESENE SEITEN FÜR EIN BUCH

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

    // ANGEMELDETEN BENUTZER UND SEINE ID PRÜFEN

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

    // BUCH MUSS ZUR BIBLIOTHEK DES BENUTZERS GEHÖREN

    private void pruefeBuchzugriff(User benutzer, Buch buch) {
        if (!bibliothekRepository.existsByBenutzerAndBuch(benutzer, buch)) {
            throw new AccessDeniedException("Dieses Buch gehört nicht zu deiner Bibliothek.");
        }
    }

    // EIGENTÜMER EINES VORHANDENEN EINTRAGS PRÜFEN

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

    // EINGABEN VALIDIEREN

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

    // BUCHLÄNGE BEIM SPEICHERN BERÜCKSICHTIGEN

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

    // HILFSMETHODEN

    private void pruefeBuchId(Long buchId) {
        if (buchId == null || buchId <= 0) {
            throw new IllegalArgumentException("Eine gültige Buch-ID ist erforderlich.");
        }
    }

    private long summiereSeiten(List<Tagebucheintrag> eintraege) {
        return eintraege.stream()
                .mapToLong(eintrag -> eintrag.getGeleseneSeiten() == null
                        ? 0 : eintrag.getGeleseneSeiten())
                .sum();
    }

    private String normalisiereNotiz(String notiz) {
        return notiz == null ? null : notiz.trim();
    }
}