//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.datatransfer;

import java.time.LocalDate;

/** Bibliotheksabschluss mit den bis zum Stichtag dokumentierten Leseseiten. */
public record Buchabschluss(Long buchId, String titel, String isbn, LocalDate bibliotheksdatum,
                            Integer buchseiten, Long dokumentierteSeiten, LocalDate letzterLesetag) {

    public interface Projektion {
        Long getBuchId();
        String getTitel();
        String getIsbn();
        LocalDate getBibliotheksdatum();
        Integer getBuchseiten();
        Long getDokumentierteSeiten();
        LocalDate getLetzterLesetag();
    }

    public Buchabschluss(Projektion zeile) {
        this(zeile.getBuchId(), zeile.getTitel(), zeile.getIsbn(), zeile.getBibliotheksdatum(),
                zeile.getBuchseiten(), zeile.getDokumentierteSeiten(), zeile.getLetzterLesetag());
    }

    public LocalDate datum() {
        return bestimmeDatum(bibliotheksdatum, buchseiten, dokumentierteSeiten, letzterLesetag);
    }

    public static LocalDate bestimmeDatum(LocalDate bibliotheksdatum, Integer buchseiten,
                                          long dokumentierteSeiten, LocalDate letzterLesetag) {
        if (buchseiten != null && buchseiten > 0 && dokumentierteSeiten == buchseiten
                && letzterLesetag != null) {
            return letzterLesetag;
        }
        return bibliotheksdatum;
    }
}
