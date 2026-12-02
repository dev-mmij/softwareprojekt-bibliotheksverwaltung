//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "challenge_teilnahme")
public class ChallengeTeilnahme {

    // Eindeutige ID der Teilnahme
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ID des Benutzers, der an der Challenge teilnimmt
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;

    // Verbindung zur Lesechallenge
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private Lesechallenge lesechallenge;

    // Datum, an dem der Benutzer beigetreten ist
    @Column(nullable = false)
    private LocalDate beitrittsdatum;

    // Aktueller Status der Teilnahme
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TeilnahmeStatus status;

    // Leerer Konstruktor für JPA
    // Initialisiert ChallengeTeilnahme.
    protected ChallengeTeilnahme() {
    }

    // Konstruktor für eine neue Teilnahme
    // Initialisiert ChallengeTeilnahme.
    public ChallengeTeilnahme(Long benutzerId,
                              Lesechallenge lesechallenge,
                              LocalDate beitrittsdatum,
                              TeilnahmeStatus status) {
        this.benutzerId = benutzerId;
        this.lesechallenge = lesechallenge;
        this.beitrittsdatum = beitrittsdatum;
        this.status = status;
    }

    // Getter
    // Gibt Id zurück.
    public Long getId() {
        return id;
    }

    // Gibt BenutzerId zurück.
    public Long getBenutzerId() {
        return benutzerId;
    }

    // Gibt Lesechallenge zurück.
    public Lesechallenge getLesechallenge() {
        return lesechallenge;
    }

    // Gibt Beitrittsdatum zurück.
    public LocalDate getBeitrittsdatum() {
        return beitrittsdatum;
    }

    // Gibt Status zurück.
    public TeilnahmeStatus getStatus() {
        return status;
    }

    // Setter
    // Setzt BenutzerId.
    public void setBenutzerId(Long benutzerId) {
        this.benutzerId = benutzerId;
    }

    // Setzt Lesechallenge.
    public void setLesechallenge(Lesechallenge lesechallenge) {
        this.lesechallenge = lesechallenge;
    }

    // Setzt Beitrittsdatum.
    public void setBeitrittsdatum(LocalDate beitrittsdatum) {
        this.beitrittsdatum = beitrittsdatum;
    }

    // Setzt Status.
    public void setStatus(TeilnahmeStatus status) {
        this.status = status;
    }
}
