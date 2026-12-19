package com.softwareprojekt.gruppe8.empfehlung.entity;

/**
 * Alle einstellbaren Parameter des Empfehlungsalgorithmus mit ihren Grenzen, ihrer Schrittweite,
 * ihrem Standardwert und einer Beschreibung für den Admin-Bereich.
 * <p>
 * Neue Parameter werden hier ergänzt. Fehlende Parameter legt die Anwendung beim Start in der Datenbank an.
 * Da Hibernate für Enum-Spalten eine Check-Constraint mit den bekannten Werten erzeugt und
 * {@code ddl-auto=update} diese nicht anpasst, muss die Constraint bei einem neuen Wert zusätzlich erweitert werden.
 *
 * @author Niklas Prell
 */
public enum EmpfehlungsparameterDefinition {
    STARTWERT_LIEBLINGSGENRE(0.0, 1.0, 0.01, 0.3, "Startwert für jedes Genre, das als Lieblingsgenre ausgewählt wurde."),
    DAUMEN_HOCH_GENRE(0.0, 1.0, 0.01, 0.15, "Wie stark ein Daumen hoch das Interesse an jedem Genre des Buches erhöht."),
    DAUMEN_HOCH_AUTOR(0.0, 1.0, 0.01, 0.3, "Wie stark ein Daumen hoch das Interesse an jedem Autor des Buches erhöht."),
    DAUMEN_RUNTER_GENRE(0.0, 1.0, 0.01, 0.2, "Wie stark ein Daumen runter das Interesse an jedem Genre des Buches senkt."),
    DAUMEN_RUNTER_AUTOR(0.0, 1.0, 0.01, 0.3, "Wie stark ein Daumen runter das Interesse an jedem Autor des Buches senkt."),
    BONUS_GEFOLGTER_AUTOR(0.0, 1.0, 0.01, 0.5, "Zusätzliches Interesse an Autoren, denen der Benutzer folgt."),
    GEWICHT_MIN(-1.0, 0.0, 0.01, -1.0, "Tiefster Wert, auf den das Interesse an einem Genre oder Autor durch Daumen runter sinken kann."),
    GEWICHT_MAX(0.5, 1.0, 0.01, 1.0, "Höchster Wert, auf den das Interesse an einem Genre oder Autor durch Daumen hoch steigen kann."),
    ANTEIL_AUTOR(0.0, 1.0, 0.01, 0.5, "Wie stark die Autoren im Vergleich zu den Genres zählen. 0 = nur Genres, 1 = Autoren zählen genauso stark wie Genres."),
    ZUFALL_MAX(0.0, 0.5, 0.01, 0.2, "Größter Zufallsanteil im Punktewert (Je höher, desto abwechslungsreicher)."),
    ENTDECKUNGSPLAETZE(0.0, 5.0, 1.0, 2.0, "Anzahl der Karten pro 10 Karten, die ein Buch aus noch unbekannten Genres und von unbekannten Autoren zeigen."),
    MINDESTABSTAND_WIEDERHOLUNG(20.0, 50.0, 1.0, 20.0, "Anzahl Karten, nach denen ein bereits gezeigtes Buch frühestens wieder erscheinen darf."),
    BONUS_NEU(0.0, 1.0, 0.01, 0.2, "Bonus für Bücher, die dem Benutzer noch nie gezeigt wurden."),
    ABZUG_UEBERSPRUNGENE(0.0, 1.0, 0.01, 0.1, "Abzug für bereits gezeigte Bücher, die der Benutzer nicht bewertet hat."),
    ABZUG_GELIKED(0.0, 1.0, 0.01, 0.5, "Abzug für bereits mit Daumen hoch bewertete Bücher, damit sie nicht ständig wiederkommen."),
    HALBWERTSZEIT_BEWERTUNG(20.0, 500.0, 10.0, 100.0, "Anzahl Karten seit der letzten Bewertung eines Buches, nach denen seine Bewertung nur noch halb so stark zählt. Höher = Bewertungen wirken länger."),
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
