package com.softwareprojekt.gruppe8.katalog.entity;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

/**
 * Autorentität, die einen Autor eines Buches repräsentiert.
 * 
 * @author Marco Mijatovic
 */

@Entity
@Table(name = "autor")
public class Autor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "autor_id")
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "biografie", length = 2000)
    private String biografie;

    @Column(name = "website")
    private String website;

    @ManyToMany(mappedBy = "autoren", fetch = FetchType.LAZY)
    private Set<Buch> buecher = new HashSet<>();

    public Autor() {}

    // Getter & Setter
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getBiografie() {
        return biografie;
    }

    public void setBiografie(String biografie) {
        this.biografie = biografie;
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public Set<Buch> getBuecher() {
        return buecher;
    }

    public void setBuecher(Set<Buch> buecher) {
        this.buecher = buecher;
    }
}