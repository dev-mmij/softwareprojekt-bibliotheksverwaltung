package com.softwareprojekt.gruppe8.konto.entity.records;

/**
 * Fertig aufbereitete Freundschaftsanfrage fuer die Anzeige.
 *
 * <p>Die View bekommt hier nur noch Strings und IDs, keine Entities. Damit
 * entfaellt der Lazy-Zugriff auf {@code anfrage.getProfil()}, der ohne
 * offene Session nicht mehr funktioniert.</p>
 *
 * @param id          Id der Anfrage, fuer Annehmen, Ablehnen und Zurueckziehen
 * @param anzeigename Anzeigename der Gegenpartei
 * @param ausgehend   {@code true} fuer selbst gesendete Anfragen
 */
public record AnfrageAnzeige(
        Long id,
        String anzeigename,
        boolean ausgehend
) {

    private static final String UNBEKANNT = "Unbekannter Nutzer";
    
    public static AnfrageAnzeige aus(
            Long id,
            String profilAnzeigename,
            boolean ausgehend
    ) {
        String name = profilAnzeigename == null || profilAnzeigename.isBlank()
                ? UNBEKANNT
                : profilAnzeigename;

        return new AnfrageAnzeige(id, name, ausgehend);
    }
}
