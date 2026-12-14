package com.softwareprojekt.gruppe8.bibliothek.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Wunschlisteneintrag;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.WunschlisteService;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Unit-Tests für den WunschlisteService: Repository und BibliothekService sind Attrappen
@ExtendWith(MockitoExtension.class)
class WunschlisteServiceTest {

    @Mock
    private WunschlisteneintragRepository wunschlisteRepository;
    @Mock
    private BibliothekService bibliothekService;

    @InjectMocks
    private WunschlisteService wunschlisteService;

    private User benutzer;
    private Buch buch;

    @BeforeEach
    void vorbereiten() {
        benutzer = new User();
        benutzer.setId(1L);
        buch = new Buch();
        buch.setId(5L);
        buch.setTitel("Der Name der Rose");
    }

    // Buch auf die Wunschliste

    @Test
    void buchHinzufuegen_neuesBuch_wirdGespeichert() {
        when(bibliothekService.istInBibliothek(benutzer, buch)).thenReturn(false);
        when(wunschlisteRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        when(wunschlisteRepository.save(any(Wunschlisteneintrag.class))).thenAnswer(aufruf -> aufruf.getArgument(0));

        Wunschlisteneintrag ergebnis = wunschlisteService.buchHinzufuegen(benutzer, buch);

        assertEquals(buch, ergebnis.getBuch());
        assertEquals(benutzer, ergebnis.getBenutzer());
        assertEquals(LocalDate.now(), ergebnis.getHinzugefuegtAm());
    }

    @Test
    void buchHinzufuegen_buchSchonInBibliothek_wirftFehler() {
        // ein Buch, das man besitzt, gehört nicht auf die Wunschliste
        when(bibliothekService.istInBibliothek(benutzer, buch)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> wunschlisteService.buchHinzufuegen(benutzer, buch));
        verify(wunschlisteRepository, never()).save(any());
    }

    @Test
    void buchHinzufuegen_schonAufWunschliste_wirftFehler() {
        when(bibliothekService.istInBibliothek(benutzer, buch)).thenReturn(false);
        when(wunschlisteRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> wunschlisteService.buchHinzufuegen(benutzer, buch));
        verify(wunschlisteRepository, never()).save(any());
    }

    // Entfernen

    @Test
    void buchEntfernen_eigenerWunsch_wirdGeloescht() {
        Wunschlisteneintrag wunsch = erstelleWunsch(7L, benutzer);
        when(wunschlisteRepository.findById(7L)).thenReturn(Optional.of(wunsch));

        wunschlisteService.buchEntfernen(benutzer, 7L);

        verify(wunschlisteRepository).delete(wunsch);
    }

    @Test
    void buchEntfernen_fremderWunsch_wirftFehler() {
        User andererBenutzer = new User();
        andererBenutzer.setId(2L);
        Wunschlisteneintrag fremderWunsch = erstelleWunsch(7L, andererBenutzer);
        when(wunschlisteRepository.findById(7L)).thenReturn(Optional.of(fremderWunsch));

        assertThrows(IllegalStateException.class,
                () -> wunschlisteService.buchEntfernen(benutzer, 7L));
        verify(wunschlisteRepository, never()).delete(any());
    }

    // In Bibliothek übernehmen

    @Test
    void inBibliothekUebernehmen_ruftBibliothekServiceMitStatusAuf() {
        Wunschlisteneintrag wunsch = erstelleWunsch(7L, benutzer);
        when(wunschlisteRepository.findById(7L)).thenReturn(Optional.of(wunsch));

        wunschlisteService.inBibliothekUebernehmen(benutzer, 7L, Lesestatus.MOECHTE_ICH_LESEN);

        // die eigentliche Arbeit (Eintrag anlegen, Wunsch löschen) macht der BibliothekService
        verify(bibliothekService).buchHinzufuegen(benutzer, buch, Lesestatus.MOECHTE_ICH_LESEN);
    }

    @Test
    void inBibliothekUebernehmen_wunschNichtGefunden_wirftFehler() {
        when(wunschlisteRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> wunschlisteService.inBibliothekUebernehmen(benutzer, 99L, null));
        verify(bibliothekService, never()).buchHinzufuegen(any(), any(), any());
    }

    // Hilfsmethode

    private Wunschlisteneintrag erstelleWunsch(Long id, User besitzer) {
        Wunschlisteneintrag wunsch = new Wunschlisteneintrag();
        ReflectionTestUtils.setField(wunsch, "id", id);
        wunsch.setBenutzer(besitzer);
        wunsch.setBuch(buch);
        wunsch.setHinzugefuegtAm(LocalDate.now());
        return wunsch;
    }
}