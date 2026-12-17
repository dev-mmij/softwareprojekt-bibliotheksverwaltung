package com.softwareprojekt.gruppe8.konto.entity;

import com.softwareprojekt.gruppe8.data.AbstractEntity;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "passwort_reset_code")
public class PasswortResetCode extends AbstractEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "code_hash", nullable = false)
    private String codeHash;

    @Column(name = "ablauf_zeit", nullable = false)
    private Instant ablaufZeit;

    @Column(name = "fehlversuche", nullable = false)
    private int fehlversuche = 0;

    @Column(name = "verwendet", nullable = false)
    private boolean verwendet = false;

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getCodeHash() { return codeHash; }
    public void setCodeHash(String codeHash) { this.codeHash = codeHash; }

    public Instant getAblaufZeit() { return ablaufZeit; }
    public void setAblaufZeit(Instant ablaufZeit) { this.ablaufZeit = ablaufZeit; }

    public int getFehlversuche() { return fehlversuche; }
    public void erhoeheFehlversuche() { this.fehlversuche++; }

    public boolean isVerwendet() { return verwendet; }
    public void setVerwendet(boolean verwendet) { this.verwendet = verwendet; }

    public boolean istAbgelaufen() {
        return Instant.now().isAfter(ablaufZeit);
    }
}
