package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Lädt und speichert die Lieblingsgenres eines Benutzers und stellt alle Genres für die Auswahl bereit.
 *
 * @author Niklas Prell
 */
@Service
public class LieblingsgenreService {
    private final UserRepository userRepository;
    private final GenreRepository genreRepository;

    /**
     * Erzeugt den Service.
     *
     * @param userRepository  Zugriff auf die Benutzer
     * @param genreRepository Zugriff auf die Genres
     */
    public LieblingsgenreService(UserRepository userRepository, GenreRepository genreRepository) {
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
    }

    /**
     * Lädt alle Genres, die als Lieblingsgenre ausgewählt werden können.
     *
     * @return alle Genres mit ID und Bezeichnung
     */
    @Transactional
    public List<GenreAuswahlDto> alleGenres() {
        return genreRepository.findAll().stream().map(this::zuGenreAuswahlDto).toList();
    }

    /**
     * Lädt die IDs der Lieblingsgenres eines Benutzers.
     *
     * @param benutzer Benutzer, dessen Lieblingsgenres geladen werden
     * @return IDs der Lieblingsgenres  (leer, wenn noch keine ausgewählt wurden)
     */
    @Transactional
    public Set<Long> ladeLieblingsgenreIds(User benutzer) {
        User neuGeladenerBenutzer = ladeBenutzer(benutzer);
        return neuGeladenerBenutzer.getLieblingsgenres().stream().map(Genre::getId).collect(Collectors.toSet());
    }

    /**
     * Ersetzt die Lieblingsgenres eines Benutzers durch die übergebene Auswahl.
     *
     * @param benutzer Benutzer, dessen Lieblingsgenres gespeichert werden
     * @param genreIds IDs der neu ausgewählten Genres
     * @throws IllegalArgumentException wenn keines der übergebenen Genres existiert
     */
    @Transactional
    public void speichereLieblingsgenres(User benutzer, Set<Long> genreIds) {
        List<Genre> neuGeladeneGenres = genreRepository.findAllById(genreIds);
        // Ohne Lieblingsgenre können keine passenden ersten Empfehlungen erzeugt werden
        if (neuGeladeneGenres.isEmpty()) {
            throw new IllegalArgumentException("Es muss mindestens ein Lieblingsgenre ausgewählt werden.");
        }
        User neuGeladenerBenutzer = ladeBenutzer(benutzer);
        neuGeladenerBenutzer.getLieblingsgenres().clear();
        neuGeladenerBenutzer.getLieblingsgenres().addAll(neuGeladeneGenres);
    }

    /**
     * Lädt den Benutzer innerhalb der aktuellen Transaktion neu, da das übergebene Objekt aus der Sitzung
     * stammt und seine Lieblingsgenres sonst nicht nachgeladen oder geändert werden können.
     *
     * @param benutzer Benutzer aus der Sitzung
     * @return derselbe Benutzer, frisch aus der Datenbank geladen
     * @throws NoSuchElementException wenn der Benutzer nicht mehr existiert
     */
    private User ladeBenutzer(User benutzer) {
        return userRepository.findById(benutzer.getId()).orElseThrow(() -> new NoSuchElementException("Benutzer " + benutzer.getId() + " existiert nicht."));
    }

    private GenreAuswahlDto zuGenreAuswahlDto(Genre genre) {
        return new GenreAuswahlDto(genre.getId(), genre.getBezeichnung());
    }
}
