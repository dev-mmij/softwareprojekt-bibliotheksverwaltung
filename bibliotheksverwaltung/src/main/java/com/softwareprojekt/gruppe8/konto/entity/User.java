package com.softwareprojekt.gruppe8.konto.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.softwareprojekt.gruppe8.data.AbstractEntity;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "application_user")
public class User extends AbstractEntity {

    @Column(name = "email", nullable = false, unique = true)
    private String email;

    @JsonIgnore
    @Column(nullable = false)
    private String hashedPassword;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rollen_id", nullable = false)
    private Rolle rolle;

    @OneToOne(
            cascade = CascadeType.ALL,
            fetch = FetchType.LAZY,
            orphanRemoval = true
    )
    private Profil profil;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_autoren",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "autor_id")
    )
    private Set<Autor> gefolgteAutoren = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "user_lieblingsgenre",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    private Set<Genre> lieblingsgenres = new HashSet<>();

    @Enumerated(EnumType.STRING)
    @Column(name = "autor_verifizierung_status", nullable = false)
    private AutorVerifizierungStatus autorVerifizierungStatus =
            AutorVerifizierungStatus.NONE;

    @Column(name = "autor_antrag_name")
    private String autorAntragName;

    @Column(name = "autor_antrag_begruendung", length = 1000)
    private String autorAntragBegruendung;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "autor_id")
    private Autor autor;

    /**
     * Zeitpunkt, bis zu dem der Nutzer für die Anmeldung gesperrt ist.
     * null bedeutet: kein Timeout.
     */
    @Column(name = "gesperrt_bis")
    private Instant gesperrtBis;

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getHashedPassword() {
        return hashedPassword;
    }

    public void setHashedPassword(String hashedPassword) {
        this.hashedPassword = hashedPassword;
    }

    public Rolle getRolle() {
        return rolle;
    }

    public void setRolle(Rolle rolle) {
        this.rolle = rolle;
    }

    public Profil getProfil() {
        return profil;
    }

    public void setProfil(Profil profil) {
        this.profil = profil;
    }

    public Set<Autor> getGefolgteAutoren() {
        return gefolgteAutoren;
    }

    public void setGefolgteAutoren(Set<Autor> gefolgteAutoren) {
        this.gefolgteAutoren = gefolgteAutoren;
    }

    public void autorFolgen(Autor autor) {
        gefolgteAutoren.add(autor);
        autor.getFollower().add(this);
    }

    public void autorNichtMehrFolgen(Autor autor) {
        gefolgteAutoren.remove(autor);
        autor.getFollower().remove(this);
    }

    public Set<Genre> getLieblingsgenres() {
        return lieblingsgenres;
    }

    public AutorVerifizierungStatus getAutorVerifizierungStatus() {
        return autorVerifizierungStatus == null
                ? AutorVerifizierungStatus.NONE
                : autorVerifizierungStatus;
    }

    public void setAutorVerifizierungStatus(
            AutorVerifizierungStatus autorVerifizierungStatus
    ) {
        this.autorVerifizierungStatus = autorVerifizierungStatus;
    }

    public String getAutorAntragName() {
        return autorAntragName;
    }

    public void setAutorAntragName(String autorAntragName) {
        this.autorAntragName = autorAntragName;
    }

    public String getAutorAntragBegruendung() {
        return autorAntragBegruendung;
    }

    public void setAutorAntragBegruendung(String autorAntragBegruendung) {
        this.autorAntragBegruendung = autorAntragBegruendung;
    }

    public Autor getAutor() {
        return autor;
    }

    public void setAutor(Autor autor) {
        this.autor = autor;
    }

    public Instant getGesperrtBis() {
        return gesperrtBis;
    }

    public void setGesperrtBis(Instant gesperrtBis) {
        this.gesperrtBis = gesperrtBis;
    }

    public boolean istAktuellGesperrt() {
        return gesperrtBis != null && gesperrtBis.isAfter(Instant.now());
    }
}