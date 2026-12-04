package com.softwareprojekt.gruppe8.konto.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "blockierung",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"blockierender_id", "blockierter_id"}
        )
)
public class Blockierung {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "blockierender_id", nullable = false)
    private User blockierender;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "blockierter_id", nullable = false)
    private User blockierter;

    @Column(name = "erstellt_am", nullable = false)
    private LocalDateTime erstelltAm;

    protected Blockierung() {
    }

    public Blockierung(User blockierender, User blockierter) {
        this.blockierender = blockierender;
        this.blockierter = blockierter;
        this.erstelltAm = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public User getBlockierender() {
        return blockierender;
    }

    public User getBlockierter() {
        return blockierter;
    }

    public LocalDateTime getErstelltAm() {
        return erstelltAm;
    }
}