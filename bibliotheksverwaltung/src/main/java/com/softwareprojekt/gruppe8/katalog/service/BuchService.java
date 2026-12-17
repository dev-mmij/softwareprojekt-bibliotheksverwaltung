package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.Optional;

/**
 * Service zur Verwaltung des Buchkatalogs (Abrufen, Suchen, Speichern, Löschen
 * sowie Veröffentlichen neuer Bücher inklusive Autoren und Genre Zuordnung)
 *
 * @author Marco Mijatovic
 */
@Service
@Transactional(readOnly = true)
public class BuchService {

    private final BuchRepository buchRepository;
    private final AutorRepository autorRepository;
    private final GenreRepository genreRepository;

    public BuchService(BuchRepository buchRepository,
                        AutorRepository autorRepository,
                        GenreRepository genreRepository) {
        this.buchRepository = buchRepository;
        this.autorRepository = autorRepository;
        this.genreRepository = genreRepository;
    }

    public List<Buch> findAllBuecher() {
        return buchRepository.findAll();
    }

    /**
     * Lädt ein Buch anhand seiner ID inklusive verknüpfter Details (Autor, Verlag, Genre),
     * um {@code LazyInitializationException} in der Oberfläche zu vermeiden.
     *
     * @param id Datenbank-ID des Buches
     * @return {@link Optional} mit dem gefundenen Buch oder leer
     */
    public Optional<Buch> findById(Long id) {
        return buchRepository.findWithDetailsById(id);
    }

    /**
     * Speichert ein neues oder aktualisiertes Buch in der Datenbank.
     *
     * @param buch das zu speichernde Buch
     * @return das gespeicherte {@link Buch}-Objekt
     * @throws IllegalArgumentException falls {@code buch} {@code null} ist
     */
    @Transactional
    public Buch saveBuch(Buch buch) {
        if (buch == null) {
            throw new IllegalArgumentException("Buch darf nicht null sein");
        }
        return buchRepository.save(buch);
    }

    /**
     * Löscht ein Buch aus der Datenbank (ignoriert {@code null}-Werte).
     *
     * @param buch das zu löschende Buch
     */
    @Transactional
    public void deleteBuch(Buch buch) {
        if (buch != null) {
            buchRepository.delete(buch);
        }
    }

    @Transactional(readOnly = true)
    public List<String> getAlleAutorenNamen() {
        return autorRepository.findAll().stream()
                .map(Autor::getName)
                .sorted()
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getAlleGenreBezeichnungen() {
        return genreRepository.findAll().stream()
                .map(Genre::getBezeichnung)
                .sorted()
                .toList();
    }

    /**
     * Veröffentlicht ein neues Buch im Katalog. Eine vorhandene ISBN wird normalisiert
     * (nur Ziffern und {@code X}). Existiert der angegebene Autor noch nicht, wird er
     * automatisch neu angelegt; ein passendes Genre wird verknüpft, sofern vorhanden.
     *
     * @param titel       Buchtitel
     * @param autorName   Name des Autors oder der Autorin
     * @param genreName   Bezeichnung des Genres
     * @param klappentext Beschreibung bzw. Klappentext
     * @param sprache     Sprache des Buches
     * @param seitenzahl  optionale Seitenzahl
     * @param isbn        optionale ISBN-10 oder ISBN-13 (mit oder ohne Bindestriche)
     * @return das neu gespeicherte {@link Buch}-Objekt
     */
    @Transactional
    public Buch veroeffentlicheBuch(String titel,
                                    String autorName,
                                    String genreName,
                                    String klappentext,
                                    String sprache,
                                    Integer seitenzahl,
                                    String isbn) {
        String cleanTitel = titel.trim();
        String cleanAutorName = autorName.trim();

        Buch neuesBuch = new Buch();
        neuesBuch.setTitel(cleanTitel);
        neuesBuch.setBeschreibung(klappentext.trim());
        neuesBuch.setSprache(sprache);

        if (seitenzahl != null) {
            neuesBuch.setSeitenzahl(seitenzahl);
        }
        if (isbn != null && !isbn.isBlank()) {
            neuesBuch.setIsbn(isbn.replaceAll("[^0-9Xx]", ""));
        }

        // Vorhandenen Autor wiederverwenden oder bei Bedarf neu anlegen
        Autor autor = autorRepository.findAll().stream()
                .filter(a -> a.getName() != null && a.getName().equalsIgnoreCase(cleanAutorName))
                .findFirst()
                .orElseGet(() -> {
                    Autor neu = new Autor();
                    neu.setName(cleanAutorName);
                    return autorRepository.save(neu);
                });
        neuesBuch.setAutoren(Set.of(autor));

        genreRepository.findAll().stream()
                .filter(g -> g.getBezeichnung() != null && g.getBezeichnung().equalsIgnoreCase(genreName))
                .findFirst()
                .ifPresent(genre -> neuesBuch.setGenres(Set.of(genre)));

        return buchRepository.save(neuesBuch);
    }
}
