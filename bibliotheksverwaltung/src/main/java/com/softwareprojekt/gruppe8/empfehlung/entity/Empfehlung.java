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
 * Ein einzelnes Buch, das einem Benutzer auf der Empfehlungsseite empfohlen wird.
 * Wird dasselbe Buch später erneut empfohlen, entsteht eine neue Empfehlung.
 *
 * @author Niklas Prell
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"benutzer_id", "position"}))
public class Empfehlung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long empfehlungId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "benutzer_id", nullable = false)
    private User benutzer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "buch_id", nullable = false)
    private Buch buch;

    @Column(nullable = false)
    private String grund;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Feedback feedback;

    @Column(nullable = false)
    private double score;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private boolean istExploration;

    // Parameterloser Konstruktor für JPA
    protected Empfehlung() {
        super();
    }

    /**
     * Erzeugt eine neue Empfehlung.
     *
     * @param benutzer       Benutzer, dem das Buch empfohlen wird
     * @param buch           empfohlenes Buch
     * @param grund          angezeigter Begründungstext
     * @param feedback       Feedback des Benutzers, bei neuen Empfehlungen {@code NICHT_BEWERTET}
     * @param score          berechneter Score des Buches
     * @param position       fortlaufende Position im Verlauf des Benutzers
     * @param istExploration {@code true}, wenn die Empfehlung auf einem Entdeckungsplatz steht
     */
    public Empfehlung(User benutzer, Buch buch, String grund, Feedback feedback, double score, int position, boolean istExploration) {
        this.benutzer = benutzer;
        this.buch = buch;
        this.grund = grund;
        this.feedback = feedback;
        this.score = score;
        this.position = position;
        this.istExploration = istExploration;
    }

    public Long getEmpfehlungId() {
        return empfehlungId;
    }

    public User getBenutzer() {
        return benutzer;
    }

    public Buch getBuch() {
        return buch;
    }

    public String getGrund() {
        return grund;
    }

    public void setFeedback(Feedback feedback) {
        this.feedback = feedback;
    }

    public Feedback getFeedback() {
        return feedback;
    }

    public double getScore() {
        return score;
    }

    public int getPosition() {
        return position;
    }

    public boolean istExploration() {
        return istExploration;
    }
}
