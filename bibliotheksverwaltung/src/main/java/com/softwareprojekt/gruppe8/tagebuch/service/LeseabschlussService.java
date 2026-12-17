//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.tagebuch.datatransfer.Buchabschluss;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
class LeseabschlussService {

    private final TagebucheintragRepository repository;

    LeseabschlussService(TagebucheintragRepository repository) {
        this.repository = repository;
    }

    // Die Aufrufer prüfen die Benutzer-ID und öffnen die Transaktion.
    List<Buchabschluss> findeAbschluesse(Long benutzerId, LocalDate start, LocalDate ende, LocalDate heute) {
        LocalDate bis = ende.isAfter(heute) ? heute : ende;
        if (bis.isBefore(start)) {
            return List.of();
        }

        Map<Long, Buchabschluss> proBuch = new LinkedHashMap<>();
        for (Buchabschluss.Projektion zeile : repository.findeGeleseneBuecherImZeitraum(
                benutzerId, Lesestatus.GELESEN, start, bis, heute)) {
            Buchabschluss abschluss = new Buchabschluss(zeile);
            LocalDate datum = abschluss.datum();
            if (datum != null && !datum.isBefore(start) && !datum.isAfter(bis)) {
                proBuch.merge(abschluss.buchId(), abschluss, (alt, neu) ->
                        alt.datum().isBefore(neu.datum()) ? alt : neu);
            }
        }
        return List.copyOf(proBuch.values());
    }
}
