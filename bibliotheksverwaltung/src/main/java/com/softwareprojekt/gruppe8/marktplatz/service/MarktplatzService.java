package com.softwareprojekt.gruppe8.marktplatz.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kaufbewertung;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufbewertungRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.math.BigDecimal;

//alle Regeln des Marktplatzes, Wer darf was kaufen, bearbeiten, löschen und Bewerten
//Service erstellt automatisch ein Objekt dieser Klasse
//Transactional speichert Jede Methode als Einheit, nichts wird halb gespeichert

@Service
@Transactional

public class MarktplatzService {
    //Repositories greifen über Service auf Datenbank zu
    private final KaufRepository kaufRepository;
    private final KaufbewertungRepository kaufbewertungRepository;
    private final AngebotRepository angebotRepository;

    // Konstruktor Spring übergibt automatisch die Repositories
    public MarktplatzService(KaufRepository kaufRepository, KaufbewertungRepository kaufbewertungRepository,
            AngebotRepository angebotRepository) {
        this.kaufRepository = kaufRepository;
        this.kaufbewertungRepository = kaufbewertungRepository;
        this.angebotRepository = angebotRepository;
    }

    // readOnly = liest nur und verändert nichts
    //gibt alle Aktiven Angebote zurück
    @Transactional(readOnly = true)
    public List<Angebot> getAktiveAngebote() {
        return angebotRepository.findByStatus(Angebot.Status.Aktiv);
    }

    //gibt alle Amgebote eines Verkäufers zurück
    @Transactional(readOnly = true)
    public List<Angebot> getMeineAngebote(User verkaeufer) {
        return angebotRepository.findByVerkaeufer(verkaeufer);
    }

    //sucht ein Angebot über ID, wenn keins vorhanden gibt null zurück
    @Transactional(readOnly = true)
    public Angebot getAngebotById(Long id) {
        return angebotRepository.findById(id).orElse(null);
    }

    //durchschnitt der Sterne, die ein Verkäufer bekommen hat
    //Keine Bewertun = null
    @Transactional(readOnly = true)
    public Double getVerkaeuferDurchschnittBewertung(User verkaeufer) {
        List<Kaufbewertung> bewertungen = kaufbewertungRepository.findByKaufAngebotVerkaeufer(verkaeufer);
        if (bewertungen.isEmpty()) {
            return null;
        }
        int summe = 0;
        for (Kaufbewertung b : bewertungen) {
            summe += b.getBewertung();
        }
        return (double) summe / bewertungen.size();
    }

    //Erstellt Angebot und speichert es
    //gerpüft ob Buch und Zustand ausgewählt und preis Sinn macht
    public Angebot angebotErstellen(User verkaeufer, Buch buch, BigDecimal preis, String beschreibung,
            Angebot.zustand zustand) {
        if (buch == null) {
            throw new IllegalStateException("Bitte ein Buch auswählen, bevor Sie ein Angebot erstellen.");
        }
        //BigDecimal.Zero = Zahl 0 in BegDecimal
        if (preis == null || preis.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Bitte einen gültigen Preis eingeben, bevor Sie ein Angebot erstellen.");
        }
        if (zustand == null) {
            throw new IllegalStateException("Bitte einen Zustand auswählen, bevor Sie ein Angebot erstellen.");
        }

        Angebot angebot = new Angebot(verkaeufer, buch, preis, beschreibung, zustand);
        return angebotRepository.save(angebot);
    }

    //Löscht ein Angebot
    //Man kann es nur löschen, wenn es existiert, dem Benutzer gehört und nicht verkauft ist
    public void angebotLoeschen(User verkaeufer, Long angebotId) {
        Angebot angebot = getAngebotById(angebotId);
        if (angebot == null) {
            throw new IllegalStateException("Angebot nicht gefunden.");
        }
        if (!angebot.getVerkaeufer().getId().equals(verkaeufer.getId())) {
            throw new IllegalStateException("Sie sind nicht berechtigt, dieses Angebot zu löschen.");
        }
        if (angebot.getStatus() == Angebot.Status.Verkauft) {
            throw new IllegalStateException("Ein Verkauftes Angebot kann nicht gelöscht werden.");
        }
        angebotRepository.delete(angebot);
    }

    //Ändert Preis, Zustand und Beschreibung von Angeboten
    //muss existieren, der gleiche User sein einen Zustand auswählen und einen gültigen Preis haben
    public Angebot angebotBearbeiten(User verkaeufer, Long angebotId, BigDecimal preis, String beschreibung, Angebot.zustand zustand) {
        Angebot angebot = getAngebotById(angebotId);
        if (angebot == null) {
            throw new IllegalStateException("Angebot nicht gefunden.");
        }
        if (!angebot.getVerkaeufer().getId().equals(verkaeufer.getId())) {
            throw new IllegalStateException("Sie sind nicht berechtigt, das Angebot zu bearbeiten.");
        }
        if (angebot.getStatus() == Angebot.Status.Verkauft) {
            throw new IllegalStateException("Ein bereits verkauftes Angebot kann nicht bearbeitet werden.");
        }
        if (preis == null || preis.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Bitte einen gültigen Preis eingeben.");
        }
        if (zustand == null) {
            throw new IllegalStateException("Bitte einen Zustand auswählen.");
        }
        angebot.setPreis(preis);
        angebot.setBeschreibung(beschreibung);
        angebot.setZustand(zustand);
        return angebotRepository.save(angebot);

    }

    //Kauft ein Angebot
    //Prüfung, ob es das Angebot gibt, noch Verfügbar ist, ob es sein eigenes Buch ist oder Keine Zahlungsart ausgewählt ist
    public Kauf kaufen(User kaeufer, Long angebotId, Kauf.Zahlungsart zahlungsart) {
        Angebot angebot = getAngebotById(angebotId);
        if (angebot == null) {
            throw new IllegalStateException("Angebot nicht gefunden.");
        }
        if (angebot.getStatus() != Angebot.Status.Aktiv) {
            throw new IllegalStateException("Dieses Buch ist nicht mehr verfügbar.");
        }
        if (angebot.getVerkaeufer().getId().equals(kaeufer.getId())) {
            throw new IllegalStateException("Sie können Ihr eigenes Buch nicht kaufen.");
        }
        if (zahlungsart == null) {
            throw new IllegalStateException("Bitte eine Zahlungsart auswählen.");
        }

        Kauf kauf = new Kauf(kaeufer, angebot, zahlungsart);
        kaufRepository.save(kauf);

        angebot.setStatus(Angebot.Status.Verkauft);
        angebotRepository.save(angebot);

        return kauf;
    }

    //alle Käufe eines Benutzers
    @Transactional(readOnly = true)
    public List<Kauf> getMeineKaeufe(User kaeufer) {
        return kaufRepository.findByKaeufer(kaeufer);
    }

    //alle Verkäufe eines Benutzers
    @Transactional(readOnly = true)
    public List<Kauf> getMeineVerkaeufe(User verkaeufer) {
        return kaufRepository.findByAngebotVerkaeufer(verkaeufer);
    }

    //prüfung ob ein Kauf bewertet wurde
    @Transactional(readOnly = true)
    public boolean hatBewertet(Kauf kauf) {
        return !kaufbewertungRepository.findByKauf(kauf).isEmpty();
    }

    //speichert eine Bewertung für den Kauf
    //prüft ob es den Verkauf gibt, der Benutzer der Käufer ist, mehr als 5 oder weniger als 1 Sternen gegeben wurden oder schon bewertet wurde
    public Kaufbewertung bewertungErstellen(User kaeufer, long kaufId, int sterne, String kommentar) {
        Kauf kauf = kaufRepository.findById(kaufId).orElse(null);
        if (kauf == null) {
            throw new IllegalStateException("Kauf nicht gefunden.");
        }

        if (!kauf.getKaeufer().getId().equals(kaeufer.getId())) {
            throw new IllegalStateException("Sie sind nicht berechtigt, diesen Kauf zu bewerten.");
        }

        if (sterne < 1 || sterne > 5) {
            throw new IllegalStateException("Ungültige Bewertung. Bitte geben Sie eine Zahl zwischen 1 und 5 ein.");
        }

        if (hatBewertet(kauf)) {
            throw new IllegalStateException("Für diesen Kauf wurde bereits eine Bewertung abgegeben.");
        }

        Kaufbewertung bewertung = new Kaufbewertung(kauf, sterne, kommentar);
        return kaufbewertungRepository.save(bewertung);
    }

}
