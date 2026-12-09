//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

// Eine Einladung beziehungsweise Teilnahme pro Benutzer und Challenge.
@Entity
@Table(name = "freunde_challenge_teilnahme",
        uniqueConstraints = @UniqueConstraint(name = "uq_fct_challenge_benutzer", columnNames = {"challenge_id", "benutzer_id"}),
        indexes = @Index(name = "idx_fct_benutzer_status", columnList = "benutzer_id,status"))
public class FreundeChallengeTeilnahme {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "challenge_id", nullable = false)
    private FreundeChallenge challenge;
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private FreundeTeilnahmeStatus status;
    @Column(name = "eingeladen_am", nullable = false)
    private LocalDate eingeladenAm;
    @Column(name = "beigetreten_am")
    private LocalDate beigetretenAm;

    protected FreundeChallengeTeilnahme() {}

    // Legt eine Einladung an; der Ersteller wird direkt Teilnehmer.
    public FreundeChallengeTeilnahme(FreundeChallenge challenge, Long benutzerId, boolean ersteller, LocalDate heute) {
        this.challenge = challenge;
        this.benutzerId = benutzerId;
        this.status = ersteller ? FreundeTeilnahmeStatus.ANGENOMMEN : FreundeTeilnahmeStatus.EINGELADEN;
        this.eingeladenAm = heute;
        this.beigetretenAm = ersteller ? heute : null;
    }

    public FreundeChallenge getChallenge() { return challenge; }
    public Long getBenutzerId() { return benutzerId; }
    public FreundeTeilnahmeStatus getStatus() { return status; }
    public LocalDate getBeigetretenAm() { return beigetretenAm; }

    // Ändert eine offene Einladung in eine Teilnahme oder Ablehnung.
    public void antworten(boolean annehmen, LocalDate heute) {
        status = annehmen ? FreundeTeilnahmeStatus.ANGENOMMEN : FreundeTeilnahmeStatus.ABGELEHNT;
        beigetretenAm = annehmen ? heute : null;
    }

    // Beendet die eigene Teilnahme.
    public void austreten() { status = FreundeTeilnahmeStatus.AUSGETRETEN; }
}
