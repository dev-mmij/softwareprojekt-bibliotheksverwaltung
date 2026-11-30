package com.softwareprojekt.gruppe8.empfehlung.algorithmus;


import java.util.Optional;

public class BegruendungsErmittlung {
    private final Interessenprofil profil;
    private final AlgorithmusInput input;
    private final double anteilAutor;

    public BegruendungsErmittlung(Interessenprofil profil, AlgorithmusInput input, double anteilAutor) {
        this.profil = profil;
        this.input = input;
        this.anteilAutor = anteilAutor;
    }

    public Begruendung bestimme(Kandidat kandidat, boolean istExploration) {
        if (istExploration) {
            return new Begruendung(Begruendungsart.ENTDECKUNG, "");
        }
        if (kandidat.klasse() == Kandidatenklasse.GELIKED) {
            return new Begruendung(Begruendungsart.BEREITS_GEMOCHT, "");
        }

        BuchInfo buch = kandidat.buch();
        Optional<Long> staerkstesGenreId = profil.getStaerkstesGenre(buch);
        Optional<Long> staerksterAutorId = profil.getStaerkstenAutor(buch);
        double gewichtStaerkstesGenre = staerkstesGenreId.map(profil::getGenreGewicht).orElse(0.0);
        double gewichtStaerksterAutor = staerksterAutorId.map(profil::getAutorGewicht).orElse(0.0) * anteilAutor;

        if (gewichtStaerksterAutor <= 0 && gewichtStaerkstesGenre <= 0) {
            return new Begruendung(Begruendungsart.ALLGEMEIN, "");
        }
        if (gewichtStaerksterAutor >= gewichtStaerkstesGenre) {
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
