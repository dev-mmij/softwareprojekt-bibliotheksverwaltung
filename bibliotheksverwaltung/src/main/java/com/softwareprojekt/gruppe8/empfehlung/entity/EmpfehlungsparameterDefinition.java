package com.softwareprojekt.gruppe8.empfehlung.entity;

/**
 * Alle einstellbaren Parameter des Empfehlungsalgorithmus mit ihren Grenzen, ihrer Schrittweite,
 * ihrem Standardwert und einer Beschreibung für den Admin-Bereich.
 * <p>
 * Neue Parameter werden hier ergänzt und beim Start der Anwendung automatisch in der Datenbank angelegt.
 *
 * @author Niklas Prell
 */
public enum EmpfehlungsparameterDefinition {
    STARTWERT_LIEBLINGSGENRE(0.0, 1.0, 0.01, 0.3, "Startwert für jedes Genre, das als Lieblingsgenre ausgewählt wurde."),
    DAUMEN_HOCH_GENRE(0.0, 1.0, 0.01, 0.15, "Erhöhung pro Genre bei Daumen hoch."),
    DAUMEN_HOCH_AUTOR(0.0, 1.0, 0.01, 0.3, "Erhöhung pro Autor bei Daumen hoch."),
    DAUMEN_RUNTER_GENRE(0.0, 1.0, 0.01, 0.2, "Senkung pro Genre bei Daumen runter."),
    DAUMEN_RUNTER_AUTOR(0.0, 1.0, 0.01, 0.3, "Senkung pro Autor bei Daumen runter."),
    BONUS_GEFOLGTER_AUTOR(0.0, 1.0, 0.01, 0.5, "Bonus für Autoren, denen der Benutzer folgt."),
    GEWICHT_MIN(-1.0, 0.0, 0.01, -1.0, "Untere Grenze eines Interessenwerts."),
    GEWICHT_MAX(0.5, 1.0, 0.01, 1.0, "Obere Grenze eines Interessenwerts."),
    ANTEIL_AUTOR(0.0, 1.0, 0.01, 0.5, "Wie stark die Autoren in die Empfehlungen zählen."),
    ZUFALL_MAX(0.0, 0.5, 0.01, 0.2, "Größter Zufallsanteil im Punktewert."),
    ENTDECKUNGSPLAETZE(0.0, 5.0, 1.0, 2.0, "Entdeckungskarten pro 10 Karten."),
    MINDESTABSTAND_WIEDERHOLUNG(20.0, 50.0, 1.0, 20.0, "Anzahl Karten, nach denen ein Buch frühestens wiederkommt."),
    BONUS_NEU(0.0, 1.0, 0.01, 0.2, "Bonus für noch nie gezeigte Bücher."),
    ABZUG_UEBERSPRUNGENE(0.0, 1.0, 0.01, 0.1, "Abzug für bereits gezeigte, nicht bewertete Bücher."),
    ABZUG_GELIKED(0.0, 1.0, 0.01, 0.5, "Abzug für bereits gelikte Bücher."),
    HALBWERTSZEIT_BEWERTUNG(20.0, 500.0, 10.0, 100.0, "Anzahl Karten, nach denen eine Bewertung nur noch halb so stark zählt."),
    MAX_BUECHER_PRO_AUTOR(1.0, 5.0, 1.0, 2.0, "Höchstanzahl an Büchern desselben Autors pro 10 Karten."),
    MAX_BUECHER_PRO_GENRE(1.0, 10.0, 1.0, 3.0, "Höchstanzahl an Büchern desselben Genres pro 10 Karten.");

    private final double minimum;
    private final double maximum;
    private final double schrittweite;
    private final double standardwert;
    private final String beschreibung;

    EmpfehlungsparameterDefinition(double minimum, double maximum, double schrittweite, double standardwert, String beschreibung) {
        this.minimum = minimum;
        this.maximum = maximum;
        this.schrittweite = schrittweite;
        this.standardwert = standardwert;
        this.beschreibung = beschreibung;
    }

    public double getMinimum() {
        return minimum;
    }

    public double getMaximum() {
        return maximum;
    }

    public double getSchrittweite() {
        return schrittweite;
    }

    public double getStandardwert() {
        return standardwert;
    }

    public String getBeschreibung() {
        return beschreibung;
    }

    /**
     * Rundet einen Wert auf die Schrittweite und begrenzt ihn auf den erlaubten Bereich.
     *
     * @param wert beliebiger Wert
     * @return nächster gültiger Wert dieses Parameters
     */
    public double naechsterGueltigerWert(double wert) {
        double gerundet = Math.round(wert / schrittweite) / (1 / schrittweite);
        return Math.max(minimum, Math.min(maximum, gerundet));
    }

    /**
     * Prüft, ob ein Wert innerhalb der Grenzen liegt und zur Schrittweite passt.
     *
     * @param wert zu prüfender Wert
     * @return {@code true}, wenn der Wert unverändert übernommen werden kann
     */
    public boolean istGueltig(double wert) {
        return naechsterGueltigerWert(wert) == wert;
    }

    /**
     * Prüft einen Wert und wirft eine Exception, wenn er ungültig ist.
     *
     * @param wert zu prüfender Wert
     * @throws IllegalArgumentException wenn der Wert außerhalb der Grenzen liegt oder nicht zur Schrittweite passt
     */
    public void pruefe(double wert) {
        if (!istGueltig(wert)) {
            throw new IllegalArgumentException("Ungültiger Wert " + wert + " für " + name());
        }
    }
}
