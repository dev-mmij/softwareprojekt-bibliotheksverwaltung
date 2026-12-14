package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.entity.records.NachrichtAnzeige;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link NachrichtService}: das Senden mit seinen Prüfungen in der
 * festgelegten Reihenfolge, das Laden der Unterhaltung und die Zähler für
 * ungelesene Nachrichten.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class NachrichtServiceTest {
    @Mock
    private NachrichtRepository nachrichtRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private BlockierungService blockierungService;
    @Mock
    private FreundschaftLookup freundschaftLookup;

    @InjectMocks
    private NachrichtService service;

    /** Stellt einen Nutzer mit gesetzter ID her. */
    private User nutzerMitId(Long id) {
        User user = new User();
        try {
            var feld = com.softwareprojekt.gruppe8.data.AbstractEntity.class
                    .getDeclaredField("id");
            feld.setAccessible(true);
            feld.set(user, id);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return user;
    }

    // ---------- sende: positiver Fall ----------

    @Test
    void sendeSpeichertEineGetrimmteNachricht() {
        when(blockierungService.blockiertEinerVonBeiden(1L, 2L)).thenReturn(false);
        when(freundschaftLookup.sindBefreundet(1L, 2L)).thenReturn(true);
        when(userRepository.getReferenceById(1L)).thenReturn(nutzerMitId(1L));
        when(userRepository.getReferenceById(2L)).thenReturn(nutzerMitId(2L));

        service.sende(1L, 2L, "  Hallo  ");

        ArgumentCaptor<Nachricht> gespeichert = ArgumentCaptor.forClass(Nachricht.class);
        verify(nachrichtRepository).save(gespeichert.capture());
        assertEquals("Hallo", gespeichert.getValue().getInhalt());
    }

    @Test
    void sendeUebernimmtAbsenderUndEmpfaengerInDieserReihenfolge() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        when(blockierungService.blockiertEinerVonBeiden(1L, 2L)).thenReturn(false);
        when(freundschaftLookup.sindBefreundet(1L, 2L)).thenReturn(true);
        when(userRepository.getReferenceById(1L)).thenReturn(absender);
        when(userRepository.getReferenceById(2L)).thenReturn(empfaenger);

        service.sende(1L, 2L, "Hallo");

        ArgumentCaptor<Nachricht> gespeichert = ArgumentCaptor.forClass(Nachricht.class);
        verify(nachrichtRepository).save(gespeichert.capture());
        assertEquals(absender, gespeichert.getValue().getAbsender());
        assertEquals(empfaenger, gespeichert.getValue().getEmpfaenger());
        assertFalse(gespeichert.getValue().isGelesen(), "Eine neue Nachricht ist ungelesen");
    }

    // ---------- sende: ablehnende Fälle ----------

    @Test
    void sendeLehntLeerenInhaltAb() {
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, 2L, "   "));
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, 2L, null));
        verifyNoInteractions(blockierungService, freundschaftLookup, nachrichtRepository);
    }

    @Test
    void sendeLehntSelbstnachrichtAb() {
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, 1L, "Hallo"));
        verifyNoInteractions(nachrichtRepository);
    }

    @Test
    void sendeLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.sende(null, 2L, "Hallo"));
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, null, "Hallo"));
        verifyNoInteractions(nachrichtRepository);
    }

    @Test
    void sendeLehntNachrichtBeiBlockierungAb() {
        when(blockierungService.blockiertEinerVonBeiden(1L, 2L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.sende(1L, 2L, "Hallo"));
        verify(nachrichtRepository, never()).save(any());
    }

    @Test
    void sendeLehntNachrichtAnNichtFreundeAb() {
        when(blockierungService.blockiertEinerVonBeiden(1L, 2L)).thenReturn(false);
        when(freundschaftLookup.sindBefreundet(1L, 2L)).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> service.sende(1L, 2L, "Hallo"));
        verify(nachrichtRepository, never()).save(any());
    }

    // ---------- sende: Reihenfolge der Prüfungen ----------

    @Test
    void sendePrueftDenInhaltVorDerBlockierung() {
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, 2L, "   "));

        verifyNoInteractions(blockierungService, freundschaftLookup, nachrichtRepository);
    }

    @Test
    void sendePrueftDieSelbstnachrichtVorDemInhalt() {
        // Beide Bedingungen sind verletzt; die Selbstnachricht muss zuerst greifen
        assertThrows(IllegalArgumentException.class, () -> service.sende(1L, 1L, "   "));

        verifyNoInteractions(blockierungService, freundschaftLookup, nachrichtRepository);
    }

    @Test
    void sendePrueftDieBlockierungVorDerFreundschaft() {
        when(blockierungService.blockiertEinerVonBeiden(1L, 2L)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> service.sende(1L, 2L, "Hallo"));

        verify(blockierungService).blockiertEinerVonBeiden(1L, 2L);
        verify(freundschaftLookup, never()).sindBefreundet(anyLong(), anyLong());
    }

    // ---------- Unterhaltung ----------

    @Test
    void findeUnterhaltungMarkiertEigeneNachrichten() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        Nachricht eigene = new Nachricht(absender, empfaenger, "von mir");
        Nachricht fremde = new Nachricht(empfaenger, absender, "von dir");
        when(nachrichtRepository.findeUnterhaltung(1L, 2L))
                .thenReturn(List.of(eigene, fremde));

        List<NachrichtAnzeige> anzeige = service.findeUnterhaltung(1L, 2L);

        assertEquals(2, anzeige.size());
        assertTrue(anzeige.get(0).eigeneNachricht(), "Die erste Nachricht stammt vom Absender");
        assertFalse(anzeige.get(1).eigeneNachricht(), "Die zweite Nachricht stammt vom Gegenüber");
    }

    @Test
    void findeUnterhaltungLiefertLeereListeOhneNachrichten() {
        when(nachrichtRepository.findeUnterhaltung(1L, 2L)).thenReturn(List.of());

        assertTrue(service.findeUnterhaltung(1L, 2L).isEmpty());
    }

    @Test
    void findeUnterhaltungLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.findeUnterhaltung(null, 2L));
        assertThrows(IllegalArgumentException.class, () -> service.findeUnterhaltung(1L, null));
        verifyNoInteractions(nachrichtRepository);
    }

    // ---------- Zähler ----------

    @Test
    void zaehleUngeleseneNachrichtenReichtDurch() {
        when(nachrichtRepository.zaehleUngelesene(1L, 2L)).thenReturn(3L);

        assertEquals(3L, service.zaehleUngeleseneNachrichten(1L, 2L));
    }

    @Test
    void zaehleUngeleseneNachrichtenLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.zaehleUngeleseneNachrichten(null, 2L));
        assertThrows(IllegalArgumentException.class,
                () -> service.zaehleUngeleseneNachrichten(1L, null));
        verifyNoInteractions(nachrichtRepository);
    }

    @Test
    void zaehleUngeleseneProAbsenderBautDieZuordnungAuf() {
        when(nachrichtRepository.zaehleUngeleseneGruppiert(1L, List.of(2L, 3L)))
                .thenReturn(List.of(new Object[]{2L, 5L}, new Object[]{3L, 1L}));

        Map<Long, Long> ergebnis = service.zaehleUngeleseneProAbsender(1L, List.of(2L, 3L));

        assertEquals(5L, ergebnis.get(2L));
        assertEquals(1L, ergebnis.get(3L));
    }

    @Test
    void zaehleUngeleseneProAbsenderFragtBeiLeererListeNicht() {
        assertTrue(service.zaehleUngeleseneProAbsender(1L, List.of()).isEmpty());
        assertTrue(service.zaehleUngeleseneProAbsender(null, List.of(2L)).isEmpty());
        verify(nachrichtRepository, never())
                .zaehleUngeleseneGruppiert(anyLong(), anyCollection());
    }

    @Test
    void zaehleUngeleseneProAbsenderLiefertLeereZuordnungOhneTreffer() {
        when(nachrichtRepository.zaehleUngeleseneGruppiert(1L, List.of(2L)))
                .thenReturn(List.of());

        assertTrue(service.zaehleUngeleseneProAbsender(1L, List.of(2L)).isEmpty());
    }

    // ---------- Als gelesen markieren ----------

    @Test
    void markiereAlsGelesenLiefertDieAnzahlDerAenderungen() {
        when(nachrichtRepository.markiereGelesen(1L, 2L)).thenReturn(4);

        assertEquals(4, service.markiereAlsGelesen(1L, 2L));
    }

    @Test
    void markiereAlsGelesenLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.markiereAlsGelesen(null, 2L));
        assertThrows(IllegalArgumentException.class, () -> service.markiereAlsGelesen(1L, null));
        verifyNoInteractions(nachrichtRepository);
    }

    @Test
    void markiereUnterhaltungAlsGelesenReichtDurch() {
        when(nachrichtRepository.markiereGelesen(1L, 2L)).thenReturn(2);

        assertEquals(2, service.markiereUnterhaltungAlsGelesen(1L, 2L));
    }

    @Test
    void markiereUnterhaltungAlsGelesenLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.markiereUnterhaltungAlsGelesen(null, 2L));
        verifyNoInteractions(nachrichtRepository);
    }
}
