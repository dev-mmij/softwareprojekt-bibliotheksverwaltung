package com.softwareprojekt.gruppe8.bibliothek.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.repository.RegalRepository;
import com.softwareprojekt.gruppe8.bibliothek.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.RegalService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// Unit-Tests für den RegalService: Repository und BibliothekService sind Attrappen
@ExtendWith(MockitoExtension.class)
class RegalServiceTest {

    @Mock
    private RegalRepository regalRepository;
    @Mock
    private BibliothekService bibliothekService;

    @InjectMocks
    private RegalService regalService;

    private User benutzer;

    @BeforeEach
    void vorbereiten() {
        benutzer = new User();
        benutzer.setId(1L);
    }

    // Regal anlegen

    @Test
    void regalAnlegen_gueltigerName_wirdGetrimmtUndGespeichert() {
        when(regalRepository.existsByBenutzerAndNameIgnoreCase(benutzer, "Klassiker")).thenReturn(false);
        when(regalRepository.save(any(Regal.class))).thenAnswer(aufruf -> aufruf.getArgument(0));

        // Leerzeichen vorne und hinten sollen entfernt werden
        Regal ergebnis = regalService.regalAnlegen(benutzer, "  Klassiker  ", "Deutsche Literatur");

        assertEquals("Klassiker", ergebnis.getName());
        assertEquals("Deutsche Literatur", ergebnis.getBeschreibung());
        assertEquals(benutzer, ergebnis.getBenutzer());
        assertEquals(LocalDate.now(), ergebnis.getErstelltAm());
    }

    // ein Test, der mit mehreren ungültigen Namen nacheinander läuft: null, "" und "   "
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void regalAnlegen_ungueltigerName_wirftFehler(String name) {
        assertThrows(IllegalArgumentException.class,
                () -> regalService.regalAnlegen(benutzer, name, null));
        verify(regalRepository, never()).save(any());
    }

    @Test
    void regalAnlegen_nameSchonVorhanden_wirftFehler() {
        when(regalRepository.existsByBenutzerAndNameIgnoreCase(benutzer, "Klassiker")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> regalService.regalAnlegen(benutzer, "Klassiker", null));
        verify(regalRepository, never()).save(any());
    }

    // Regal bearbeiten

    @Test
    void regalBearbeiten_nurGrossKleinschreibungGeaendert_istErlaubt() {
        Regal regal = erstelleRegal(3L, "klassiker", benutzer);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(regal));

        Regal ergebnis = regalService.regalBearbeiten(benutzer, 3L, "Klassiker", null);

        // derselbe Name, nur anders geschrieben: darf sich nicht selbst als doppelt finden
        assertEquals("Klassiker", ergebnis.getName());
        verify(regalRepository, never()).existsByBenutzerAndNameIgnoreCase(any(), any());
    }

    @Test
    void regalBearbeiten_aufVorhandenenNamen_wirftFehler() {
        Regal regal = erstelleRegal(3L, "Uni", benutzer);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(regal));
        when(regalRepository.existsByBenutzerAndNameIgnoreCase(benutzer, "Klassiker")).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> regalService.regalBearbeiten(benutzer, 3L, "Klassiker", null));
        // der alte Name bleibt erhalten
        assertEquals("Uni", regal.getName());
    }

    @Test
    void regalBearbeiten_fremdesRegal_wirftFehler() {
        User andererBenutzer = new User();
        andererBenutzer.setId(2L);
        Regal fremdesRegal = erstelleRegal(3L, "Uni", andererBenutzer);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(fremdesRegal));

        assertThrows(IllegalStateException.class,
                () -> regalService.regalBearbeiten(benutzer, 3L, "Mein Regal", null));
        assertEquals("Uni", fremdesRegal.getName());
    }

    // Regal löschen

    @Test
    void regalLoeschen_eigenesRegal_wirdGeloescht() {
        Regal regal = erstelleRegal(3L, "Uni", benutzer);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(regal));

        regalService.regalLoeschen(benutzer, 3L);

        verify(regalRepository).delete(regal);
    }

    @Test
    void regalLoeschen_regalNichtGefunden_wirftFehler() {
        when(regalRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> regalService.regalLoeschen(benutzer, 99L));
        verify(regalRepository, never()).delete(any());
    }

    // Bücher einsortieren

    @Test
    void buchHinzufuegen_legtEintragInsRegal() {
        Regal regal = erstelleRegal(3L, "Uni", benutzer);
        Bibliothekseintrag eintrag = erstelleEintrag(10L);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(regal));
        when(bibliothekService.eintragDesBenutzersLaden(benutzer, 10L)).thenReturn(eintrag);

        regalService.buchHinzufuegen(benutzer, 3L, 10L);

        assertTrue(regal.getEintraege().contains(eintrag));
    }

    @Test
    void buchEntfernen_nimmtEintragAusDemRegal() {
        Regal regal = erstelleRegal(3L, "Uni", benutzer);
        Bibliothekseintrag eintrag = erstelleEintrag(10L);
        regal.getEintraege().add(eintrag);
        when(regalRepository.findById(3L)).thenReturn(Optional.of(regal));
        when(bibliothekService.eintragDesBenutzersLaden(benutzer, 10L)).thenReturn(eintrag);

        regalService.buchEntfernen(benutzer, 3L, 10L);

        assertFalse(regal.getEintraege().contains(eintrag));
    }

    @Test
    void regalZuordnungSetzen_hakenWerdenUebernommen() {
        // vorher: Buch steht nur in "Klassiker" – im Dialog wird stattdessen nur "Uni" angehakt
        Bibliothekseintrag eintrag = erstelleEintrag(10L);
        Regal klassiker = erstelleRegal(1L, "Klassiker", benutzer);
        Regal uni = erstelleRegal(2L, "Uni", benutzer);
        klassiker.getEintraege().add(eintrag);
        when(bibliothekService.eintragDesBenutzersLaden(benutzer, 10L)).thenReturn(eintrag);
        when(regalRepository.findByBenutzerOrderByNameAsc(benutzer)).thenReturn(List.of(klassiker, uni));

        regalService.regalZuordnungSetzen(benutzer, 10L, Set.of(2L));

        assertFalse(klassiker.getEintraege().contains(eintrag));
        assertTrue(uni.getEintraege().contains(eintrag));
    }

    @Test
    void getRegalMitBuechern_fremdesRegal_wirftFehler() {
        User andererBenutzer = new User();
        andererBenutzer.setId(2L);
        Regal fremdesRegal = erstelleRegal(3L, "Uni", andererBenutzer);
        when(regalRepository.findWithEintraegeById(3L)).thenReturn(Optional.of(fremdesRegal));

        assertThrows(IllegalStateException.class,
                () -> regalService.getRegalMitBuechern(benutzer, 3L));
    }

    // Hilfsmethoden

    private Regal erstelleRegal(Long id, String name, User besitzer) {
        Regal regal = new Regal();
        ReflectionTestUtils.setField(regal, "id", id);
        regal.setName(name);
        regal.setBenutzer(besitzer);
        regal.setErstelltAm(LocalDate.now());
        return regal;
    }

    private Bibliothekseintrag erstelleEintrag(Long id) {
        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        ReflectionTestUtils.setField(eintrag, "id", id);
        eintrag.setBenutzer(benutzer);
        return eintrag;
    }
}