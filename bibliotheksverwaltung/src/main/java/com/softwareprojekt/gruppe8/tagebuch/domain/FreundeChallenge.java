//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

// Private Lesechallenge; Benutzer- und Buch-IDs verweisen logisch auf bestehende Module.
@Entity
@Table(name = "freunde_challenge", indexes = @Index(name = "idx_fc_ersteller_ende", columnList = "ersteller_id,enddatum"))
public class FreundeChallenge {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "ersteller_id", nullable = false)
    private Long erstellerId;
    @Column(nullable = false, length = 120)
    private String titel;
    @Column(nullable = false, length = 1000)
    private String beschreibung;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private FreundeChallengeTyp typ;
    @Column(name = "buch_id")
    private Long buchId;
    @Column(name = "buch_titel", length = 255)
    private String buchTitel;
    @Column(nullable = false)
    private int zielwert;
    @Column(nullable = false)
    private LocalDate startdatum;
    @Column(nullable = false)
    private LocalDate enddatum;
    @Column(nullable = false)
    private boolean beendet;
    @Column(name = "beendet_am")
    private LocalDate beendetAm;

    protected FreundeChallenge() {}

    // Erstellt eine private Challenge mit unveränderlichem Ziel und Zeitraum.
    public FreundeChallenge(Long erstellerId, String titel, String beschreibung, FreundeChallengeTyp typ,
                            Long buchId, String buchTitel, int zielwert, LocalDate startdatum, LocalDate enddatum) {
        this.erstellerId = erstellerId;
        this.titel = titel;
        this.beschreibung = beschreibung;
        this.typ = typ;
        this.buchId = buchId;
        this.buchTitel = buchTitel;
        this.zielwert = zielwert;
        this.startdatum = startdatum;
        this.enddatum = enddatum;
    }

    public Long getId() { return id; }
    public Long getErstellerId() { return erstellerId; }
    public String getTitel() { return titel; }
    public String getBeschreibung() { return beschreibung; }
    public FreundeChallengeTyp getTyp() { return typ; }
    public Long getBuchId() { return buchId; }
    public String getBuchTitel() { return buchTitel; }
    public int getZielwert() { return zielwert; }
    public LocalDate getStartdatum() { return startdatum; }
    public LocalDate getEnddatum() { return enddatum; }
    public boolean isBeendet() { return beendet; }
    public LocalDate getBeendetAm() { return beendetAm; }

    // Beendet die Challenge vorzeitig ohne Löschen der Teilnahmehistorie.
    public void beenden(LocalDate heute) { beendet = true; beendetAm = heute; }
}
