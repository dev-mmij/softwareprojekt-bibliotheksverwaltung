package com.softwareprojekt.gruppe8.empfehlung.algorithmus;

import java.util.Optional;

/**
 * Ermittelt für einen Vorschlag den Grund, aus dem er empfohlen wird.
 * Geliefert wird kein fertiger Text, sondern eine strukturierte Begründung aus Art und Bezug
 * (Name des Genres oder Autors).
 *
 * @author Niklas Prell
 */
public class BegruendungsErmittlung {

    /**
     * Mindestbeitrag, den der stärkste Autor zum Score leisten muss, um als Begründung genannt zu werden. Verhindert,
     * dass ein durch den Verfall fast vergessener Autor eine deutlich stärkere Genre-Begründung verdrängt.
     */
    private static final double MINDESTBEITRAG_AUTOR = 0.05;
    private final Interessenprofil interessenprofil;
    private final AlgorithmusInput input;
    private final double anteilAutor;

    /**
     * Erzeugt eine Begründungsermittlung für eine Empfehlungsrunde.
     *
     * @param interessenprofil Gewichte der Genres und Autoren für den Benutzer
     * @param input            Bücher, Verlauf, Lieblingsgenres, gefolgte Autoren und ausgeschlossene Bücher des Benutzers
     *                         (Benötigt für die Ermittlung der Begründung)
     * @param anteilAutor      Faktor, mit dem der Beitrag der Autoren gewichtet wird (Parameter ANTEIL_AUTOR)
     */
    public BegruendungsErmittlung(Interessenprofil interessenprofil, AlgorithmusInput input, double anteilAutor) {
        this.interessenprofil = interessenprofil;
        this.input = input;
        this.anteilAutor = anteilAutor;
    }

    /**
     * Ermittelt die Begründung bestehend aus der Art der Begründung und dem Bezug. Die Erstellung erfolgt regelbasiert, wobei
     * die Regeln einer Prioritätsreihenfolge folgen:
     * <ol>
     *     <li>Entdeckungsplatz: {@code Begruendungsart.ENTDECKUNG}</li>
     *     <li>Bereits gelikt: {@code Begruendungsart.BEREITS_GEMOCHT}</li>
     *     <li>Weder Genre noch Autor mit positivem Gewicht: {@code Begruendungsart.ALLGEMEIN}</li>
     *     <li>Autor mit einem Beitrag von mindestens {@link #MINDESTBEITRAG_AUTOR} oder kein Genre mit positivem Gewicht:
     *     {@code Begruendungsart.GEFOLGTER_AUTOR}, wenn der Benutzer dem Autor folgt, sonst {@code Begruendungsart.GEMOCHTER_AUTOR}</li>
     *     <li>Sonst das stärkste Genre: {@code Begruendungsart.LIEBLINGSGENRE}, wenn es ein Lieblingsgenre ist,
     *     sonst {@code Begruendungsart.GEMOCHTES_GENRE}</li>
     * </ol>
     * Der Autor hat Vorrang vor dem Genre, weil er eine konkretere Verbindung darstellt, auch wenn das Genre rechnerisch stärker gewichtet ist.
     *
     * @param kandidat       der Kandidat, für den die Begründung ermittelt wird
     * @param istExploration ob der Kandidat auf einem Entdeckungsplatz steht
     * @return Begründung aus Art und Bezug; der Bezug ist leer, wenn die Art keinen Namen benötigt
     */
    public Begruendung bestimme(Kandidat kandidat, boolean istExploration) {
        if (istExploration) {
            return new Begruendung(Begruendungsart.ENTDECKUNG, "");
        }
        if (kandidat.klasse() == Kandidatenklasse.GELIKED) {
            return new Begruendung(Begruendungsart.BEREITS_GEMOCHT, "");
        }

        BuchInfo buch = kandidat.buch();
        Optional<Long> staerkstesGenreId = interessenprofil.getStaerkstesGenre(buch);
        Optional<Long> staerksterAutorId = interessenprofil.getStaerkstenAutor(buch);
        double gewichtStaerkstesGenre = staerkstesGenreId.map(interessenprofil::getGenreGewicht).orElse(0.0);
        double gewichtStaerksterAutor = staerksterAutorId.map(interessenprofil::getAutorGewicht).orElse(0.0) * anteilAutor;

        if (gewichtStaerksterAutor <= 0 && gewichtStaerkstesGenre <= 0) {
            return new Begruendung(Begruendungsart.ALLGEMEIN, "");
        }
        if (gewichtStaerksterAutor >= MINDESTBEITRAG_AUTOR || gewichtStaerkstesGenre <= 0) {
            Long autorId = staerksterAutorId.orElseThrow();
            String autorName = buch.autoren().get(autorId);
            if (input.gefolgteAutorIds().contains(autorId)) {
                return new Begruendung(Begruendungsart.GEFOLGTER_AUTOR, autorName);
            } else {
                return new Begruendung(Begruendungsart.GEMOCHTER_AUTOR, autorName);
            }
        } else {
            Long genreId = staerkstesGenreId.orElseThrow();
            String genreBezeichnung = buch.genres().get(genreId);
            if (input.lieblingsgenreIds().contains(genreId)) {
                return new Begruendung(Begruendungsart.LIEBLINGSGENRE, genreBezeichnung);
            } else {
                return new Begruendung(Begruendungsart.GEMOCHTES_GENRE, genreBezeichnung);
            }
        }
    }
}
