package com.softwareprojekt.gruppe8.katalog.config;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.entity.Verlag;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.katalog.repository.VerlagRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
CommandLineRunner, der beim Start der Anwendung ausgeführt wird und den Katalog mit Daten aus einer CSV-Datei initialisiert.
Wenn die Bücher bereits in der Datenbank vorhanden sind, werden sie nicht erneut hinzugefügt.
Neu hinzugefügte Bücher werden in der Konsole ausgegeben.

@author Marco Mijatovic
*/

@Configuration
public class KatalogDataInitializer {

    @Bean
    CommandLineRunner initKatalogDaten(BuchRepository buchRepo,
                                    AutorRepository autorRepo,
                                    GenreRepository genreRepo,
                                    VerlagRepository verlagRepo) {
        return args -> {
            // 1. Bereits vorhandene Daten einmalig in den Arbeitsspeicher laden
            Set<String> vorhandeneIsbns = buchRepo.findAll().stream()
                    .map(Buch::getIsbn)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());

            // Key-Value Paare aus dem Namen und dem vollständigen Objekt aus der DB
            Map<String, Verlag> verlagCache = verlagRepo.findAll().stream()
                    .collect(Collectors.toMap(Verlag::getName, Function.identity(), (a, b) -> a));

            Map<String, Autor> autorCache = autorRepo.findAll().stream()
                    .collect(Collectors.toMap(Autor::getName, Function.identity(), (a, b) -> a));

            Map<String, Genre> genreCache = genreRepo.findAll().stream()
                    .collect(Collectors.toMap(Genre::getBezeichnung, Function.identity(), (a, b) -> a));

            List<Buch> neueBuecher = new ArrayList<>();

            // 2. CSV komplett durchgehen und nur neue Bücher ergänzen
            ClassPathResource resource = new ClassPathResource("buecher_seed.csv");
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {

                // Kopfzeile überspringen
                String line = reader.readLine();

                while ((line = reader.readLine()) != null) {
                    if (line.isBlank()) continue;

                    String[] parts = line.split(";");
                    String titel = parts[0].trim();
                    String isbn = parts[1].trim();

                    // Überspringen, falls das Buch schon in der DB (oder in dieser CSV doppelt) ist
                    if (vorhandeneIsbns.contains(isbn)) {
                        continue;
                    }

                    int seitenzahl = Integer.parseInt(parts[2].trim());
                    String verlagName = parts[3].trim();
                    String[] autorNamen = parts[4].split("\\|");
                    String[] genreNamen = parts[5].split("\\|");

                    // Vorhandenen Verlag nutzen oder neu anlegen
                    Verlag verlag = verlagCache.computeIfAbsent(verlagName, name -> {
                        Verlag v = new Verlag();
                        v.setName(name);
                        return verlagRepo.save(v);
                    });

                    // Vorhandene Autoren nutzen oder neu anlegen
                    Set<Autor> autoren = new HashSet<>();
                    for (String aName : autorNamen) {
                        String cleanName = aName.trim();
                        Autor autor = autorCache.computeIfAbsent(cleanName, name -> {
                            Autor a = new Autor();
                            a.setName(name);
                            return autorRepo.save(a);
                        });
                        autoren.add(autor);
                    }

                    // Vorhandene Genres nutzen oder neu anlegen
                    Set<Genre> genres = new HashSet<>();
                    for (String gName : genreNamen) {
                        String cleanGenre = gName.trim();
                        Genre genre = genreCache.computeIfAbsent(cleanGenre, name -> {
                            Genre g = new Genre();
                            g.setBezeichnung(name);
                            return genreRepo.save(g);
                        });
                        genres.add(genre);
                    }

                    Buch buch = new Buch();
                    buch.setTitel(titel);
                    buch.setIsbn(isbn);
                    buch.setSeitenzahl(seitenzahl);
                    buch.setVerlag(verlag);
                    buch.setAutoren(autoren);
                    buch.setGenres(genres);

                    neueBuecher.add(buch);
                    vorhandeneIsbns.add(isbn);
                }
            }

            // Falls neue Bücher gefunden wurden, diese in die Datenbank speichern
            if (!neueBuecher.isEmpty()) {
                buchRepo.saveAll(neueBuecher);
                System.out.println(neueBuecher.size() + " neue Bücher aus CSV importiert!");
            } 
            else {
                System.out.println("Katalog ist bereits auf dem aktuellen Stand der CSV.");
            }
        };
    }
}