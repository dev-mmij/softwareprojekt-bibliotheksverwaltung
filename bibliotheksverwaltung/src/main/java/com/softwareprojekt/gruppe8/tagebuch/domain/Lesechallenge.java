//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "lesechallenge")
public class Lesechallenge {

    // Eindeutige ID der Challenge
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Titel der Challenge
    @Column(nullable = false)
    private String titel;

    // Beschreibung der Challenge
    @Column(length = 2000)
    private String beschreibung;

    // Art der Challenge: Jahr, Monat oder täglich
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ChallengeTyp typ;

    // Beginn der Challenge
    @Column(nullable = false)
    private LocalDate startdatum;

    // Ende der Challenge
    @Column(nullable = false)
    private LocalDate enddatum;

    // Zielwert: Anzahl Bücher oder Seiten pro Tag
    @Column(nullable = false)
    private Integer zielWert;

    // Punkte als Belohnung
    @Column(nullable = false)
    private Integer belohnungPunkte;

    // Name des Abzeichens
    @Column(length = 100)
    private String abzeichenName;

    // Zeigt, ob die Challenge verfügbar ist
    @Column(nullable = false)
    private boolean aktiv;

    // Kennzeichnet logisch gelöschte Challenges.
    @Column(nullable = false)
    private boolean geloescht = false;

    // Leerer Konstruktor für JPA
    // Initialisiert Lesechallenge.
    protected Lesechallenge() {
    }

    // Konstruktor für neue Challenges
    // Initialisiert Lesechallenge.
    public Lesechallenge(
            String titel,
            String beschreibung,
            ChallengeTyp typ,
            LocalDate startdatum,
            LocalDate enddatum,
            Integer zielWert,
            Integer belohnungPunkte,
            String abzeichenName) {

        this.titel = titel;
        this.beschreibung = beschreibung;
        this.typ = typ;
        this.startdatum = startdatum;
        this.enddatum = enddatum;
        this.zielWert = zielWert;
        this.belohnungPunkte = belohnungPunkte;
        this.abzeichenName = abzeichenName;
        this.aktiv = true;
    }

    // Getter
    // Gibt Id zurück.
    public Long getId() {
        return id;
    }

    // Gibt Titel zurück.
    public String getTitel() {
        return titel;
    }

    // Gibt Beschreibung zurück.
    public String getBeschreibung() {
        return beschreibung;
    }

    // Gibt Typ zurück.
    public ChallengeTyp getTyp() {
        return typ;
    }

    // Gibt Startdatum zurück.
    public LocalDate getStartdatum() {
        return startdatum;
    }

    // Gibt Enddatum zurück.
    public LocalDate getEnddatum() {
        return enddatum;
    }

    // Gibt ZielWert zurück.
    public Integer getZielWert() {
        return zielWert;
    }

    // Gibt BelohnungPunkte zurück.
    public Integer getBelohnungPunkte() {
        return belohnungPunkte;
    }

    // Gibt AbzeichenName zurück.
    public String getAbzeichenName() {
        return abzeichenName;
    }

    // Gibt den Aktivierungsstatus zurück.
    public boolean isAktiv() {
        return aktiv;
    }

    // Setter
    // Setzt Titel.
    public void setTitel(String titel) {
        this.titel = titel;
    }

    // Setzt Beschreibung.
    public void setBeschreibung(String beschreibung) {
        this.beschreibung = beschreibung;
    }

    // Setzt Typ.
    public void setTyp(ChallengeTyp typ) {
        this.typ = typ;
    }

    // Setzt Startdatum.
    public void setStartdatum(LocalDate startdatum) {
        this.startdatum = startdatum;
    }

    // Setzt Enddatum.
    public void setEnddatum(LocalDate enddatum) {
        this.enddatum = enddatum;
    }

    // Setzt ZielWert.
    public void setZielWert(Integer zielWert) {
        this.zielWert = zielWert;
    }

    // Setzt BelohnungPunkte.
    public void setBelohnungPunkte(Integer belohnungPunkte) {
        this.belohnungPunkte = belohnungPunkte;
    }

    // Setzt AbzeichenName.
    public void setAbzeichenName(String abzeichenName) {
        this.abzeichenName = abzeichenName;
    }

    // Setzt Aktiv.
    public void setAktiv(boolean aktiv) {
        this.aktiv = aktiv;
    }
    // Gibt den Löschstatus zurück.
    public boolean isGeloescht() { return geloescht; }

    // Setzt den Löschstatus.
    public void setGeloescht(boolean geloescht) { this.geloescht = geloescht; }
}
