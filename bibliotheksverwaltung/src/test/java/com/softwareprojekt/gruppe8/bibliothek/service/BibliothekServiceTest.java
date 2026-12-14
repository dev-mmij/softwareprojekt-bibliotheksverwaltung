package com.softwareprojekt.gruppe8.bibliothek.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.RegalRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

// Unit-Tests für den BibliothekService ohne Datenbank:
// die Repositories und der ChallengeService werden durch Attrappen (Mocks) ersetzt
@ExtendWith(MockitoExtension.class)
class BibliothekServiceTest {
    @Mock
    private BibliothekseintragRepository eintragRepository;
    @Mock
    private RegalRepository regalRepository;
    @Mock
    private WunschlisteneintragRepository wunschlisteRepository;
    @Mock
    private ChallengeService challengeService;

    // echter Service, bekommt die Mocks oben über den Konstruktor
    @InjectMocks
    private BibliothekService bibliothekService;
    private User benutzer;
    private Buch buch;

    @BeforeEach
    void vorbereiten() {
        benutzer = new User();
        benutzer.setId(1L);
        buch = new Buch();
        buch.setId(5L);
        buch.setTitel("Faust");
    }
    //Buch hinzufügen
    @Test
    void buchHinzufuegen_ohneStatus_speichertEintragUndEntferntWunsch() {
        //gegeben: Buch ist noch nicht in der Bibliothek
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        saveGibtEintragZurueck();

        //wenn
        Bibliothekseintrag ergebnis = bibliothekService.buchHinzufuegen(benutzer, buch, null);

        //dann
        assertEquals(buch, ergebnis.getBuch());
        assertEquals(benutzer, ergebnis.getBenutzer());
        assertEquals(LocalDate.now(), ergebnis.getHinzugefuegtAm());
        assertNull(ergebnis.getLesestatus());
        assertNull(ergebnis.getReadlistPosition());
        verify(wunschlisteRepository).deleteByBenutzerAndBuch(benutzer, buch);
    }
    @Test
    void buchHinzufuegen_buchSchonVorhanden_wirftFehler() {
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> bibliothekService.buchHinzufuegen(benutzer, buch, null));
        verify(eintragRepository, never()).save(any());
    }

    @Test
    void buchHinzufuegen_moechteIchLesen_kommtAnsEndeDerReadlist() {
        // auf der Readlist stehen schon 2 Bücher
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        when(eintragRepository.countByBenutzerAndLesestatus(benutzer, Lesestatus.MOECHTE_ICH_LESEN)).thenReturn(2L);
        saveGibtEintragZurueck();

        Bibliothekseintrag ergebnis = bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.MOECHTE_ICH_LESEN);

        // das neue Buch bekommt Platz 3
        assertEquals(3, ergebnis.getReadlistPosition());
    }

    @Test
    void buchHinzufuegen_gelesenOhneDatum_beendetAmIstHeute() {
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        saveGibtEintragZurueck();

        Bibliothekseintrag ergebnis = bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.GELESEN);

        assertEquals(LocalDate.now(), ergebnis.getBeendetAm());
    }

    @Test
    void buchHinzufuegen_gelesenMitDatum_setztGewaehltesDatum() {
        LocalDate oktober = LocalDate.of(2026, 10, 15);
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        saveGibtEintragZurueck();

        Bibliothekseintrag ergebnis = bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.GELESEN, oktober);

        assertEquals(oktober, ergebnis.getBeendetAm());
    }

    @Test
    void buchHinzufuegen_datumHeute_istErlaubt() {
        // Grenzwert: heute ist der letzte erlaubte Tag
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);
        saveGibtEintragZurueck();

        Bibliothekseintrag ergebnis = bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.GELESEN, LocalDate.now());

        assertEquals(LocalDate.now(), ergebnis.getBeendetAm());
    }

    @Test
    void buchHinzufuegen_datumMorgen_wirftFehler() {
        // Grenzwert: morgen ist der erste nicht erlaubte Tag
        LocalDate morgen = LocalDate.now().plusDays(1);
        when(eintragRepository.existsByBenutzerAndBuch(benutzer, buch)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.GELESEN, morgen));
        verify(eintragRepository, never()).save(any());
    }

    // Lesestatus ändern

    @Test
    void lesestatusAendern_leseIchGerade_setztBegonnenAm() {
        Bibliothekseintrag eintrag = erstelleEintrag(10L, null, null);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));

        bibliothekService.lesestatusAendern(benutzer, 10L, Lesestatus.LESE_ICH_GERADE);

        assertEquals(Lesestatus.LESE_ICH_GERADE, eintrag.getLesestatus());
        assertEquals(LocalDate.now(), eintrag.getBegonnenAm());
        assertNull(eintrag.getBeendetAm());
    }

    @Test
    void lesestatusAendern_erneutLesen_behaeltBegonnenAmUndLoeschtBeendetAm() {
        // Buch wurde im November schon einmal gelesen
        Bibliothekseintrag eintrag = erstelleEintrag(10L, Lesestatus.GELESEN, null);
        eintrag.setBegonnenAm(LocalDate.of(2026, 11, 1));
        eintrag.setBeendetAm(LocalDate.of(2026, 11, 20));
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));

        bibliothekService.lesestatusAendern(benutzer, 10L, Lesestatus.LESE_ICH_GERADE);

        assertEquals(LocalDate.of(2026, 11, 1), eintrag.getBegonnenAm());
        assertNull(eintrag.getBeendetAm());
    }

    @Test
    void lesestatusAendern_gelesen_setztBeendetAmUndPrueftChallenges() {
        Bibliothekseintrag eintrag = erstelleEintrag(10L, Lesestatus.LESE_ICH_GERADE, null);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));

        bibliothekService.lesestatusAendern(benutzer, 10L, Lesestatus.GELESEN);

        assertEquals(LocalDate.now(), eintrag.getBeendetAm());
        verify(challengeService).pruefeAbschluesse(1L);
    }

    @Test
    void lesestatusAendern_gleicherStatus_speichertNichts() {
        Bibliothekseintrag eintrag = erstelleEintrag(10L, Lesestatus.GELESEN, null);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));

        bibliothekService.lesestatusAendern(benutzer, 10L, Lesestatus.GELESEN);

        verify(eintragRepository, never()).save(any());
        verify(challengeService, never()).pruefeAbschluesse(any());
    }

    @Test
    void lesestatusAendern_buchVerlaesstReadlist_restWirdNeuNummeriert() {
        // Platz 1 wird abgebrochen, die Bücher auf Platz 2 und 3 rücken nach
        Bibliothekseintrag eintrag = erstelleEintrag(10L, Lesestatus.MOECHTE_ICH_LESEN, 1);
        Bibliothekseintrag zweites = erstelleEintrag(11L, Lesestatus.MOECHTE_ICH_LESEN, 2);
        Bibliothekseintrag drittes = erstelleEintrag(12L, Lesestatus.MOECHTE_ICH_LESEN, 3);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));
        when(eintragRepository.findByBenutzerAndLesestatusOrderByReadlistPositionAsc(benutzer, Lesestatus.MOECHTE_ICH_LESEN))
                .thenReturn(List.of(zweites, drittes));

        bibliothekService.lesestatusAendern(benutzer, 10L, Lesestatus.ABGEBROCHEN);

        assertNull(eintrag.getReadlistPosition());
        assertEquals(1, zweites.getReadlistPosition());
        assertEquals(2, drittes.getReadlistPosition());
    }

    @Test
    void lesestatusAendern_eintragGehoertAnderemBenutzer_wirftFehler() {
        // Eintrag gehört benutzer (ID 1), aufgerufen wird von einem anderen Benutzer (ID 2)
        User andererBenutzer = new User();
        andererBenutzer.setId(2L);
        Bibliothekseintrag eintrag = erstelleEintrag(10L, null, null);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));

        assertThrows(IllegalStateException.class,
                () -> bibliothekService.lesestatusAendern(andererBenutzer, 10L, Lesestatus.GELESEN));
        verify(eintragRepository, never()).save(any());
    }

    @Test
    void lesestatusAendern_eintragNichtGefunden_wirftFehler() {
        when(eintragRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> bibliothekService.lesestatusAendern(benutzer, 99L, Lesestatus.GELESEN));
    }

    // Readlist-Reihenfolge

    @Test
    void readlistReihenfolgeAendern_vergibtPositionenNachNeuerReihenfolge() {
        Bibliothekseintrag erstes = erstelleEintrag(1L, Lesestatus.MOECHTE_ICH_LESEN, 1);
        Bibliothekseintrag zweites = erstelleEintrag(2L, Lesestatus.MOECHTE_ICH_LESEN, 2);
        when(eintragRepository.findByBenutzerAndLesestatusOrderByReadlistPositionAsc(benutzer, Lesestatus.MOECHTE_ICH_LESEN))
                .thenReturn(List.of(erstes, zweites));

        // die beiden Bücher tauschen
        bibliothekService.readlistReihenfolgeAendern(benutzer, List.of(2L, 1L));

        assertEquals(1, zweites.getReadlistPosition());
        assertEquals(2, erstes.getReadlistPosition());
    }

    @Test
    void readlistReihenfolgeAendern_idPasstNichtZurReadlist_wirftFehler() {
        Bibliothekseintrag erstes = erstelleEintrag(1L, Lesestatus.MOECHTE_ICH_LESEN, 1);
        when(eintragRepository.findByBenutzerAndLesestatusOrderByReadlistPositionAsc(benutzer, Lesestatus.MOECHTE_ICH_LESEN))
                .thenReturn(List.of(erstes));

        // ID 99 steht gar nicht auf der Readlist (z.B. veralteter Stand in einem zweiten Browser-Tab)
        assertThrows(IllegalArgumentException.class,
                () -> bibliothekService.readlistReihenfolgeAendern(benutzer, List.of(1L, 99L)));
    }

    //Buch entfernen

    @Test
    void buchEntfernen_nimmtBuchAusAllenRegalenUndLoescht() {
        Bibliothekseintrag eintrag = erstelleEintrag(10L, null, null);
        Regal regal = new Regal();
        regal.getEintraege().add(eintrag);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));
        when(regalRepository.findByBenutzerOrderByNameAsc(benutzer)).thenReturn(List.of(regal));

        bibliothekService.buchEntfernen(benutzer, 10L);

        assertTrue(regal.getEintraege().isEmpty());
        verify(eintragRepository).delete(eintrag);
    }

    @Test
    void buchEntfernen_vonDerReadlist_restWirdNeuNummeriert() {
        Bibliothekseintrag eintrag = erstelleEintrag(10L, Lesestatus.MOECHTE_ICH_LESEN, 1);
        Bibliothekseintrag rest = erstelleEintrag(11L, Lesestatus.MOECHTE_ICH_LESEN, 2);
        when(eintragRepository.findById(10L)).thenReturn(Optional.of(eintrag));
        when(eintragRepository.findByBenutzerAndLesestatusOrderByReadlistPositionAsc(benutzer, Lesestatus.MOECHTE_ICH_LESEN))
                .thenReturn(List.of(rest));

        bibliothekService.buchEntfernen(benutzer, 10L);

        verify(eintragRepository).delete(eintrag);
        assertEquals(1, rest.getReadlistPosition());
    }

    @Test
    void buchEntfernenPerBuch_buchNichtInBibliothek_wirftFehler() {
        when(eintragRepository.findByBenutzerAndBuch(benutzer, buch)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> bibliothekService.buchEntfernen(benutzer, buch));
        verify(eintragRepository, never()).delete(any());
    }

    // Buch-IDs für andere Bereiche

    @Test
    void ladeBuchIds_kombiniertBibliothekUndWunschliste() {
        when(eintragRepository.findBuchIdsByBenutzer(benutzer)).thenReturn(Set.of(1L, 2L));
        when(wunschlisteRepository.findBuchIdsByBenutzer(benutzer)).thenReturn(Set.of(3L));

        assertEquals(Set.of(1L, 2L, 3L), bibliothekService.ladeBuchIds(benutzer));
    }

    //Hilfsmethoden

    // save(...) gibt einfach den gespeicherten Eintrag zurück, wie eine echte Datenbank
    private void saveGibtEintragZurueck() {
        when(eintragRepository.save(any(Bibliothekseintrag.class))).thenAnswer(aufruf -> aufruf.getArgument(0));
    }

    // erstellt einen Eintrag des Testbenutzers mit fester ID, Status und Readlist-Position
    private Bibliothekseintrag erstelleEintrag(Long id, Lesestatus status, Integer position) {
        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        // die ID hat keinen Setter (die vergibt sonst die Datenbank), deshalb per ReflectionTestUtils
        ReflectionTestUtils.setField(eintrag, "id", id);
        eintrag.setBenutzer(benutzer);
        eintrag.setBuch(buch);
        eintrag.setLesestatus(status);
        eintrag.setReadlistPosition(position);
        eintrag.setHinzugefuegtAm(LocalDate.now());
        return eintrag;
    }
}