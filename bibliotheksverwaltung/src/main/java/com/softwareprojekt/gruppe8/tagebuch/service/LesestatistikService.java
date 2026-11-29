package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.domain.Tagebucheintrag;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
public class LesestatistikService {

    private final BibliothekService bibliothekService;
    private final TagebuchService tagebuchService;

    // KONSTRUKTOR
    public LesestatistikService(BibliothekService bibliothekService,
                                TagebuchService tagebuchService) {
        this.bibliothekService = bibliothekService;
        this.tagebuchService = tagebuchService;
    }

    // LIEST UND BERECHNET DIE PERSÖNLICHE LESESTATISTIK
    @Transactional(readOnly = true)
    public Lesestatistik berechneStatistik(User benutzer) {
        if (benutzer == null || benutzer.getId() == null) {
            throw new IllegalArgumentException("Ein angemeldeter Benutzer ist erforderlich.");
        }

        LocalDate heute = LocalDate.now();
        YearMonth aktuellerMonat = YearMonth.from(heute);
        LocalDate jahresbeginn = heute.withDayOfYear(1);

        List<Bibliothekseintrag> bibliothek = bibliothekService.getBibliothek(benutzer);
        List<Tagebucheintrag> tagebuch = tagebuchService.findeEintraegeImZeitraum(
                benutzer.getId(), jahresbeginn, heute);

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
            if (status != Lesestatus.GELESEN || eintrag.getBeendetAm() == null) {
                continue;
            }

            LocalDate beendetAm = eintrag.getBeendetAm();
            if (beendetAm.getYear() != heute.getYear() || beendetAm.isAfter(heute)) {
                continue;
            }

            gelesenImJahr++;
            buecherProMonat[beendetAm.getMonthValue() - 1]++;
            if (YearMonth.from(beendetAm).equals(aktuellerMonat)) {
                gelesenImMonat++;
            }
        }

        int seitenImMonat = 0;
        for (Tagebucheintrag eintrag : tagebuch) {
            if (eintrag.getDatum() != null
                    && YearMonth.from(eintrag.getDatum()).equals(aktuellerMonat)
                    && eintrag.getGeleseneSeiten() != null
                    && eintrag.getGeleseneSeiten() > 0) {
                seitenImMonat += eintrag.getGeleseneSeiten();
            }
        }

        double seitenProKalendertag = (double) seitenImMonat / heute.getDayOfMonth();
        return new Lesestatistik(heute.getYear(), gelesenImJahr, gelesenImMonat,
                geplant, aktuell, seitenImMonat, seitenProKalendertag, buecherProMonat);
    }

    // DATEN FÜR DIE ANZEIGE, OHNE EIGENE DATENBANKTABELLE
    public record Lesestatistik(int jahr,
                                int gelesenImJahr,
                                int gelesenImMonat,
                                int geplant,
                                int aktuell,
                                int seitenImMonat,
                                double seitenProKalendertag,
                                int[] buecherProMonat) {
        public Lesestatistik {
            buecherProMonat = buecherProMonat.clone();
        }

        @Override
        public int[] buecherProMonat() {
            return buecherProMonat.clone();
        }
    }
}
