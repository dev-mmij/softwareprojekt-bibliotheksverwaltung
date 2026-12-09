//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

@Service
public class LesestatistikService {

    private final BibliothekService bibliothekService;
    private final TagebuchService tagebuchService;
    private final BelohnungService belohnungService;
    private final LeseabschlussService leseabschlussService;

    // Initialisiert die benötigten Dienste.
    public LesestatistikService(BibliothekService bibliothekService,
                                TagebuchService tagebuchService, BelohnungService belohnungService,
                                LeseabschlussService leseabschlussService) {
        this.bibliothekService = bibliothekService;
        this.tagebuchService = tagebuchService;
        this.belohnungService = belohnungService;
        this.leseabschlussService = leseabschlussService;
    }

    // Berechnet die persönliche Jahres- und Monatsstatistik.
    @Transactional(readOnly = true)
    public Lesestatistik berechneStatistik(User benutzer) {
        return berechneStatistik(benutzer, null);
    }

    // Berechnet die Kennzahlen für den ausgewählten Monat des aktuellen Jahres.
    // Ohne Monatsauswahl gelten die Kennzahlen des aktuellen Monats.
    @Transactional(readOnly = true)
    public Lesestatistik berechneStatistik(User benutzer, Month monat) {
        if (benutzer == null || benutzer.getId() == null) {
            throw new IllegalArgumentException("Ein angemeldeter Benutzer ist erforderlich.");
        }

        // Prüft den Benutzer vor dem Zugriff auf die Bibliothek.
        tagebuchService.pruefeZugriff(benutzer.getId());

        LocalDate heute = LocalDate.now();
        YearMonth aktuellerMonat = YearMonth.from(heute);
        YearMonth statistikMonat = monat == null
                ? aktuellerMonat : YearMonth.of(heute.getYear(), monat);
        if (statistikMonat.isAfter(aktuellerMonat)) {
            throw new IllegalArgumentException("Der ausgewählte Monat liegt in der Zukunft.");
        }
        LocalDate monatsbeginn = statistikMonat.atDay(1);
        LocalDate monatsende = statistikMonat.equals(aktuellerMonat)
                ? heute : statistikMonat.atEndOfMonth();

        List<Bibliothekseintrag> bibliothek = bibliothekService.getBibliothek(benutzer);
        Map<LocalDate, Integer> tagessummen = tagebuchService.findeTagessummen(
                benutzer.getId(), monatsbeginn, monatsende);

        int gelesenImJahr = 0;
        int gelesenImMonat = 0;
        int geplant = 0;
        int aktuell = 0;
        int[] buecherProMonat = new int[12];

        for (Bibliothekseintrag eintrag : bibliothek) {
            Lesestatus status = eintrag.getLesestatus();
            if (status == Lesestatus.MOECHTE_ICH_LESEN) {
                geplant++;
            }
            if (status == Lesestatus.LESE_ICH_GERADE) {
                aktuell++;
            }
        }

        for (Buchabschluss abschluss : leseabschlussService.findeAbschluesse(
                benutzer.getId(), heute.withDayOfYear(1), heute, heute)) {
            LocalDate beendetAm = abschluss.datum();
            gelesenImJahr++;
            buecherProMonat[beendetAm.getMonthValue() - 1]++;
            if (YearMonth.from(beendetAm).equals(statistikMonat)) {
                gelesenImMonat++;
            }
        }

        int seitenImMonat = Math.toIntExact(tagessummen.values().stream().mapToLong(Integer::longValue).sum());

        // Vergangene Monate zählen vollständig, der aktuelle Monat bis einschließlich heute.
        double seitenProKalendertag = (double) seitenImMonat / monatsende.getDayOfMonth();
        return new Lesestatistik(heute.getYear(), gelesenImJahr, gelesenImMonat,
                geplant, aktuell, seitenImMonat, seitenProKalendertag, buecherProMonat,
                belohnungService.berechneLeseserie(benutzer.getId()));
    }

    // Daten
    public record Lesestatistik(int jahr,
                                int gelesenImJahr,
                                int gelesenImMonat,
                                int geplant,
                                int aktuell,
                                int seitenImMonat,
                                double seitenProKalendertag,
                                int[] buecherProMonat,
                                BelohnungService.Leseserie leseserie) {
        // Kopiert die Monatswerte beim Erstellen des Records.
        public Lesestatistik {
            buecherProMonat = buecherProMonat.clone();
        }

        // Gibt eine Kopie der Monatswerte zurück.
        @Override
        public int[] buecherProMonat() {
            return buecherProMonat.clone();
        }
    }
}