package com.softwareprojekt.gruppe8.marktplatz;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kaufbewertung;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufbewertungRepository;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;

public class MarktplatzServiceTest {
    private AngebotRepository angebotRepository;
    private KaufRepository kaufRepository;
    private KaufbewertungRepository kaufbewertungRepository;
    private MarktplatzService marktplatzService;

    private User verkaeufer;
    private User kaeufer;
    private Buch buch;

    @BeforeEach 
    void vorbereiten() {
        angebotRepository = mock(AngebotRepository.class);
        kaufRepository = mock(KaufRepository.class);
        kaufbewertungRepository = mock(KaufbewertungRepository.class);
        marktplatzService = new MarktplatzService(kaufRepository, kaufbewertungRepository, angebotRepository);

        verkaeufer = new User();
        verkaeufer.setId(1L);
        kaeufer = new User();
        kaeufer.setId(2L);
        buch = new Buch();
    }

    private Angebot erstelleAngebot(){
        Angebot angebot = new Angebot(verkaeufer, buch, new BigDecimal("10.00"), "Test", Angebot.zustand.Gut);

        when(angebotRepository.findById(5L)).thenReturn(Optional.of(angebot));
            return angebot;
    }

    @Test
    void angebotErstellenMitPreisNullWirftFehler() {
        assertThrows(IllegalStateException.class,
                () -> marktplatzService.angebotErstellen(verkaeufer, buch, BigDecimal.ZERO, "Test", Angebot.zustand.Gut));
    }

    @Test
    void angebotErstellenOhneZustandWirftFehler() {
        assertThrows(IllegalStateException.class,
                () -> marktplatzService.angebotErstellen(verkaeufer, buch, new BigDecimal("5"), "Test", null));
    }

    @Test
    void eigenesBuchKannManNichtKaufen() {
        erstelleAngebot();
        assertThrows(IllegalStateException.class,
                () -> marktplatzService.kaufen(verkaeufer, 5L, Kauf.Zahlungsart.PayPal));
    }

    @Test
    void verkauftesBuchKannManNichtKaufen() {
        Angebot angebot = erstelleAngebot();
        angebot.setStatus(Angebot.Status.Verkauft);
        assertThrows(IllegalStateException.class,
                () -> marktplatzService.kaufen(kaeufer, 5L, Kauf.Zahlungsart.PayPal));
    }

    @Test
    void kaufenSetztAngebotAufVerkauft() {
        Angebot angebot = erstelleAngebot();
        marktplatzService.kaufen(kaeufer, 5L, Kauf.Zahlungsart.PayPal);
        assertEquals(Angebot.Status.Verkauft, angebot.getStatus());
    }

    @Test
    void fremdesAngebotKannManNichtBearbeiten() {
        erstelleAngebot();
        assertThrows(IllegalStateException.class,
                () -> marktplatzService.angebotBearbeiten(kaeufer, 5L, new BigDecimal("8"), "Neu", Angebot.zustand.Gut));
    }

    @Test
    void angebotBearbeitenAendertPreis() {
        Angebot angebot = erstelleAngebot();
        marktplatzService.angebotBearbeiten(verkaeufer, 5L, new BigDecimal("8.00"), "Neu", Angebot.zustand.SehrGut);
        assertEquals(new BigDecimal("8.00"), angebot.getPreis());
        assertEquals(Angebot.zustand.SehrGut, angebot.getZustand());
    }

    @Test
    void durchschnittOhneBewertungenIstNull() {
        when(kaufbewertungRepository.findByKaufAngebotVerkaeufer(verkaeufer)).thenReturn(List.of());
        assertNull(marktplatzService.getVerkaeuferDurchschnittBewertung(verkaeufer));
    }

    @Test
    void durchschnittWirdRichtigBerechnet() {
        Kauf kauf = new Kauf(kaeufer, erstelleAngebot(), Kauf.Zahlungsart.PayPal);
        List<Kaufbewertung> bewertungen = List.of(
                new Kaufbewertung(kauf, 4, "Gut"),
                new Kaufbewertung(kauf, 5, "Super"));
        when(kaufbewertungRepository.findByKaufAngebotVerkaeufer(verkaeufer)).thenReturn(bewertungen);
        assertEquals(4.5, marktplatzService.getVerkaeuferDurchschnittBewertung(verkaeufer));
    }
}

