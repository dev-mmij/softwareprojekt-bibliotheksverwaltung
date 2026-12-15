package com.softwareprojekt.gruppe8.konto.entity.records;

/**
 * Fertig aufbereitete Freundschaftsanfrage fuer die Anzeige.
**/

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
