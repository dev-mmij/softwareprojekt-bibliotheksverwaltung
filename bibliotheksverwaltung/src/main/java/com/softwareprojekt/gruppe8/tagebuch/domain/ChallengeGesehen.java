//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

// Speichert den Lesestatus einer offiziellen oder privaten Challenge pro Benutzer.
@Entity
@Table(name = "challenge_gesehen", uniqueConstraints = @UniqueConstraint(
        name = "uq_challenge_gesehen", columnNames = {"benutzer_id", "art", "challenge_id"}))
public class ChallengeGesehen {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "benutzer_id", nullable = false)
    private Long benutzerId;
    @Column(nullable = false, length = 10)
    private String art;
    @Column(name = "challenge_id", nullable = false)
    private Long challengeId;
    @Column(name = "gesehen_am", nullable = false)
    private LocalDateTime gesehenAm;

    protected ChallengeGesehen() {}
}
