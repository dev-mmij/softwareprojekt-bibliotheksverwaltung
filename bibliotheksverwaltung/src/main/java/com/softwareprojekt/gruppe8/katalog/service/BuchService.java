package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.katalog.repository.VerlagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.Optional;

@Service
@Transactional(readOnly = true) //Verknüpfte Daten wie Autor, Verlag und Genre werden mitgeladen, um LazyInitializationException in Vaadin zu vermeiden
public class BuchService {

    private final BuchRepository buchRepository;
    private final AutorRepository autorRepository;
    private final GenreRepository genreRepository;
    private final VerlagRepository verlagRepository;

    public BuchService(BuchRepository buchRepository,
                    AutorRepository autorRepository,
                    GenreRepository genreRepository,
                    VerlagRepository verlagRepository) {
        this.buchRepository = buchRepository;
        this.autorRepository = autorRepository;
        this.genreRepository = genreRepository;
        this.verlagRepository = verlagRepository;
    }

    public List<Buch> findAllBuecher() {
        return buchRepository.findAll();
    }

    public List<Buch> searchByTitel(String suchbegriff) {
        if (suchbegriff == null || suchbegriff.isBlank()) {
            return buchRepository.findAll();
        }
        return buchRepository.findByTitelContainingIgnoreCase(suchbegriff.trim());
    }

    public Optional<Buch> findById(Long id) {
        return buchRepository.findWithDetailsById(id);
    }

    @Transactional
    public Buch saveBuch(Buch buch) {
        if (buch == null) {
            throw new IllegalArgumentException("Buch darf nicht null sein");
        }
        return buchRepository.save(buch);
    }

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
