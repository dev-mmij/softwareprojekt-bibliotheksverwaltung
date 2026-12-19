package com.softwareprojekt.gruppe8.empfehlung.entity;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * Feedback (Daumen hoch oder runter) eines Benutzers zu einem empfohlenen Buch.
 * Das Feedback gilt pro Buch und nicht pro einzelner Empfehlung: Wird dasselbe Buch
 * erneut empfohlen, bleibt das Feedback erhalten. Gespeichert werden nur
 * {@code LIKE} und {@code DISLIKE}. Nimmt der Benutzer sein Feedback zurück, wird der Eintrag gelöscht.
 * Die Position ist die neueste Position im Verlauf des Benutzers zum Zeitpunkt der Bewertung.
 * Ab dort zählt die Halbwertszeit, mit der das Feedback im Interessenprofil an Gewicht verliert.
 *
 * @author Niklas Prell
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "buch_id"}))
public class Empfehlungsfeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long empfehlungsfeedbackId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User benutzer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buch_id", nullable = false)
    private Buch buch;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Feedback feedback;

    @Column(nullable = false)
    private int position;

    // Parameterloser Konstruktor für JPA
    protected Empfehlungsfeedback() {
        super();
    }

    /**
     * Erzeugt ein neues Feedback.
     *
     * @param benutzer Benutzer, der das Feedback gibt
     * @param buch     bewertetes Buch
     * @param feedback {@code LIKE} oder {@code DISLIKE}
     * @param position neueste Position im Verlauf des Benutzers zum Zeitpunkt der Bewertung
     */
    public Empfehlungsfeedback(User benutzer, Buch buch, Feedback feedback, int position) {
        this.benutzer = benutzer;
        this.buch = buch;
        this.feedback = feedback;
        this.position = position;
    }

    public Long getEmpfehlungsfeedbackId() {
        return empfehlungsfeedbackId;
    }

    public User getBenutzer() {
        return benutzer;
    }

    public Buch getBuch() {
        return buch;
    }

    public Feedback getFeedback() {
        return feedback;
    }

    public void setFeedback(Feedback feedback) {
        this.feedback = feedback;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }
}
