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

@Service
public class LieblingsgenreService {
    private final UserRepository userRepository;
    private final GenreRepository genreRepository;

    public LieblingsgenreService(UserRepository userRepository, GenreRepository genreRepository) {
        this.userRepository = userRepository;
        this.genreRepository = genreRepository;
    }

    @Transactional
    public List<GenreAuswahlDto> alleGenres() {
        return genreRepository.findAll().stream().map(this::zuGenreAuswahl).toList();
    }

    @Transactional
    public Set<Long> ladeLieblingsgenreIds(User benutzer) {
        User neuGeladenerBenutzer = ladeBenutzer(benutzer);
        return neuGeladenerBenutzer.getLieblingsgenres().stream().map(Genre::getId).collect(Collectors.toSet());
    }

    @Transactional
    public void speichereLieblingsgenres(User benutzer, Set<Long> genreIds) {
        User neuGeladenerBenutzer = ladeBenutzer(benutzer);
        List<Genre> neuGeladeneGenres = genreRepository.findAllById(genreIds);
        neuGeladenerBenutzer.getLieblingsgenres().clear();
        neuGeladenerBenutzer.getLieblingsgenres().addAll(neuGeladeneGenres);
    }

    private User ladeBenutzer(User benutzer) {
        return userRepository.findById(benutzer.getId()).orElseThrow(() -> new NoSuchElementException("Benutzer " + benutzer.getId() + " existiert nicht."));
    }

    private GenreAuswahlDto zuGenreAuswahl(Genre genre) {
        return new GenreAuswahlDto(genre.getId(), genre.getBezeichnung());
    }
}
