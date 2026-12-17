package com.softwareprojekt.gruppe8.katalog.util;

import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchAngabenCard;
import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchHochladenCard;

import java.util.ArrayList;
import java.util.List;

/**
 * Validiert alle Pflichtangaben und Voraussetzungen vor dem Hochladen bzw. Veröffentlichen eines Buches.
 * Liefert ein ValidationResult mit Status-Flag und passender Meldung für die Benutzeroberfläche.
 * 
 * @author Marco Mijatovic
 */

public class BuchUploadValidator {

    /**
     * Ergebnis der Validierung.
     *
     * @param valid         true, wenn alle Pflichtangaben gültig und vollständig sind
     * @param statusMessage Hinweistext für die UI (z. B. Bereit-Meldung oder Hinweis auf fehlende Felder)
     */
    public record ValidationResult(boolean valid, String statusMessage) {}

    /**
     * Prüft sämtliche Eingabefelder, die hochgeladene Buchdatei sowie die Rechtebestätigung.
     *
     * @param angaben           Karte mit den eingegebenen Buch-Metadaten (Titel, Autor, ISBN etc.)
     * @param buchHochladenCard Upload-Komponente für die Buchdatei
     * @param rechteBestaetigt  true, wenn der Nutzer die Veröffentlichungsrechte bestätigt hat
     * @return ein ValidationResult mit Validierungsstatus und benutzerfreundlicher Meldung
     */
    public ValidationResult validate(BuchAngabenCard angaben,
                                    BuchHochladenCard buchHochladenCard,
                                    boolean rechteBestaetigt) {
        List<String> fehlend = new ArrayList<>();

        // Alle Pflichtfelder und Voraussetzungen prüfen und fehlende Einträge sammeln
        if (isBlank(angaben.getTitel())) fehlend.add("der Buchtitel");
        if (isBlank(angaben.getAutor())) fehlend.add("Autor/in");
        if (isBlank(angaben.getGenre())) fehlend.add("das Genre");
        if (isBlank(angaben.getKlappentext())) fehlend.add("der Klappentext");
        if (isBlank(angaben.getSprache())) fehlend.add("die Sprache");
        if (angaben.getSeiten() == null || angaben.getSeiten() < 1) fehlend.add("die Seitenzahl");
        if (!isValidIsbn(angaben.getIsbn())) fehlend.add("eine gültige ISBN");
        if (!buchHochladenCard.hasFile()) fehlend.add("die Buchdatei");
        if (!rechteBestaetigt) fehlend.add("die Rechtebestätigung");

        if (fehlend.isEmpty()) {
            return new ValidationResult(true, "* Erforderlich · Bereit zum Veröffentlichen.");
        }
        if (fehlend.size() == 1) {
            return new ValidationResult(false, "* Erforderlich · Zum Veröffentlichen fehlt noch " + fehlend.get(0) + ".");
        }
        return new ValidationResult(false, "* Erforderlich · Bitte fülle noch alle Pflichtfelder aus (" + fehlend.size() + " offen).");
    }

    /**
     * Hilfsmethode gegen NPE (prüft ob null, wenn nicht -> value.isBlank() aufrufen)
     * Verhindert, dass Leerzeichen genutzt werden, um Pflichtfelder zu umgehen
     */
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private boolean isValidIsbn(String isbn) {
        if (isBlank(isbn)) {
            return false;
        }
        String clean = isbn.replaceAll("[^0-9Xx]", "");
        return clean.length() == 10 || clean.length() == 13;
    }
}