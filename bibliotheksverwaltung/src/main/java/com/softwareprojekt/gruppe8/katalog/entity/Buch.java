package com.softwareprojekt.gruppe8.katalog.entity;

import org.springframework.core.io.ClassPathResource;
import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

/**
 * Buch-Entität, die die Informationen eines Buches in der Bibliotheksverwaltung repräsentiert.
 * 
 * @author Marco Mijatovic
 */

@Entity
@Table(name = "buch")
public class Buch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "buch_id")
    private Long id;

    @Column(nullable = false)
    private String titel;

    @Column(unique = true)
    private String isbn;

    private Integer seitenzahl;

    @Column(columnDefinition = "TEXT")
    private String beschreibung;

    @Column(length = 100)
    private String sprache;

    @Column(columnDefinition = "TEXT")
    private String leseprobe;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verlag_id")
    private Verlag verlag;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "buch_autor",
        joinColumns = @JoinColumn(name = "buch_id"),
        inverseJoinColumns = @JoinColumn(name = "autor_id")
    )
    private Set<Autor> autoren = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "buch_genre",
        joinColumns = @JoinColumn(name = "buch_id"),
        inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    private Set<Genre> genres = new HashSet<>();

    public Buch() {}

    // Getter & Setter 

    // Methode, um die URL des Buchcovers zu erhalten (erst lokal, dann über die OpenLibrary API)
    public String getCoverUrl() {
        if (this.isbn == null || this.isbn.isBlank()) {
            return "/images/cover-placeholder.png";
        }
        String cleanIsbn = this.isbn.replaceAll("[^0-9Xx]", "");

        // 1. Prüfen, ob ein lokales Cover im images/covers-Ordner existiert
        for (String ext : new String[]{".jpg", ".jpeg", ".png", ".webp"}) {
            String relativePath = "images/covers/" + cleanIsbn + ext;
            if (new ClassPathResource("META-INF/resources/" + relativePath).exists()) {
                return "/" + relativePath;
            }
        }

        // 2. Fallback auf OpenLibrary API, falls lokal nicht vorhanden (?default=false wirft HTTP 404 wenn kein Cover vorhanden ist -> wird in BuchCard.java abgefangen)
        return "https://covers.openlibrary.org/b/isbn/" + cleanIsbn + "-L.jpg?default=false";
    }

    public Long getId() {
        return id;
    }
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitel() {
        return titel;
    }
    public void setTitel(String titel) {
        this.titel = titel;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
    }

    public Integer getSeitenzahl() {
        return seitenzahl;
    }
    public void setSeitenzahl(Integer seitenzahl) {
        this.seitenzahl = seitenzahl;
    }

    public String getSprache() {
        return sprache;
    }

    public void setSprache(String sprache) {
        this.sprache = sprache;
    }

    public String getBeschreibung() {
        return beschreibung;
    }

    public void setBeschreibung(String beschreibung) {
        this.beschreibung = beschreibung;
    }

    public String getLeseprobe() {
        return leseprobe;
    }

    public void setLeseprobe(String leseprobe) {
        this.leseprobe = leseprobe;
    }

    public Verlag getVerlag() {
        return verlag;
    }
    public void setVerlag(Verlag verlag) {
        this.verlag = verlag;
    }

    public Set<Autor> getAutoren() {
        return autoren;
    }
    public void setAutoren(Set<Autor> autoren) {
        this.autoren = autoren;
    }

    public Set<Genre> getGenres() {
        return genres;
    }
    public void setGenres(Set<Genre> genres) {
        this.genres = genres;
    }
}
