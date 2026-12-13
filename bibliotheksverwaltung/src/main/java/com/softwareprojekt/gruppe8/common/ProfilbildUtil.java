package com.softwareprojekt.gruppe8.common;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Erzeugt die Data-URL für ein Profilbild bzw. das Initialen-Platzhalterbild.
 * Beide Views (MainLayout und ProfilView) nutzen dieselbe Methode, damit das
 * Standardbild überall identisch aussieht.
 */
public final class ProfilbildUtil {

    /** Kantenlänge, in der Profilbilder gespeichert werden. */
    public static final int KANTENLAENGE_GESPEICHERT = 256;

    /** Maximale Dateigröße eines Uploads in Bytes. */
    public static final long MAX_UPLOAD_BYTES = 5L * 1024 * 1024;

    private static final String FARBE_HINTERGRUND = "#D1D5DB";
    private static final String FARBE_SCHRIFT = "#7A2E3A";
    private static final String KEUERZEL_FALLBACK = "?";

    private ProfilbildUtil() {
    }

    /**
     * Liefert eine Data-URL für die Anzeige: das Bild, wenn eines vorhanden ist,
     * sonst einen Kreis mit den Initialen.
     *
     * @param bild        Bilddaten, darf {@code null} oder leer sein
     * @param contentType MIME-Typ der Bilddaten, darf {@code null} sein
     * @param vorname     Vorname für die Initialen
     * @param nachname    Nachname für die Initialen
     * @param groesse     Kantenlänge der Anzeige in Pixel
     * @return Data-URL für {@code Image.setSrc}
     */
    public static String dataUrl(
            byte[] bild,
            String contentType,
            String vorname,
            String nachname,
            int groesse
    ) {
        if (bild != null && bild.length > 0) {
            String typ = contentType == null || contentType.isBlank()
                    ? "image/jpeg"
                    : contentType;
            return "data:" + typ + ";base64,"
                    + Base64.getEncoder().encodeToString(bild);
        }

        return initialenDataUrl(vorname, nachname, groesse);
    }

    /**
     * Erzeugt das Platzhalterbild mit Initialen als SVG-Data-URL.
     *
     * @param vorname  Vorname, darf {@code null} sein
     * @param nachname Nachname, darf {@code null} sein
     * @param groesse  Kantenlänge in Pixel
     * @return Data-URL des SVG
     */
    public static String initialenDataUrl(
            String vorname,
            String nachname,
            int groesse
    ) {
        String kuerzel = erstelleKuerzel(vorname, nachname);
        int rand = groesse / 2;
        int schriftgroesse = Math.max(10, Math.round(groesse * 0.32f));

        String svg = "<svg xmlns='http://www.w3.org/2000/svg'"
                + " width='" + groesse + "' height='" + groesse + "'"
                + " viewBox='0 0 " + groesse + " " + groesse + "'>"
                + "<circle cx='" + rand + "' cy='" + rand + "' r='" + rand + "'"
                + " fill='" + FARBE_HINTERGRUND + "'/>"
                + "<text x='" + rand + "' y='" + rand + "'"
                + " text-anchor='middle' dominant-baseline='central'"
                + " font-family='Arial, sans-serif'"
                + " font-size='" + schriftgroesse + "' font-weight='600'"
                + " fill='" + FARBE_SCHRIFT + "'>"
                + escapeXml(kuerzel)
                + "</text></svg>";

        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(
                svg.getBytes(StandardCharsets.UTF_8)
        );
    }

    /**
     * Kürzel aus den ersten Buchstaben von Vor- und Nachname.
     *
     * @param vorname  Vorname, darf {@code null} sein
     * @param nachname Nachname, darf {@code null} sein
     * @return Kürzel in Großbuchstaben, nie leer
     */
    public static String erstelleKuerzel(String vorname, String nachname) {
        String kuerzel = (ersterBuchstabe(vorname) + ersterBuchstabe(nachname))
                .toUpperCase();

        return kuerzel.isBlank() ? KEUERZEL_FALLBACK : kuerzel;
    }

    private static String ersterBuchstabe(String wert) {
        return wert == null || wert.isBlank() ? "" : wert.substring(0, 1);
    }

    private static String escapeXml(String wert) {
        return wert
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
