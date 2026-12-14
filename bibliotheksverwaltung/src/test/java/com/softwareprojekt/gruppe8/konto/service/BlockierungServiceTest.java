package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Blockierung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.BlockierungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link BlockierungService}: Setzen, Aufheben und Prüfen einer
 * Blockierung. Die Blockierung ist gerichtet, deshalb wird auch geprüft, dass
 * die Reihenfolge der beiden Nutzer erhalten bleibt.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class BlockierungServiceTest {
    @Mock
    private BlockierungRepository blockierungRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private BlockierungService service;

    private User nutzer(long id) {
        User user = new User();
        // Die ID vergibt sonst die Datenbank; für die Tests setzen wir sie direkt.
        return user;
    }

    private void legeNutzer(long erster, long zweiter) {
        User a = new User();
        User b = new User();
        when(userRepository.findById(erster)).thenReturn(Optional.of(a));
        when(userRepository.findById(zweiter)).thenReturn(Optional.of(b));
    }

    // ---------- blockiere ----------

    @Test
    void blockiereLegtEinenEintragInDerUebergebenenRichtungAn() {
        User a = new User();
        User b = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));
        when(userRepository.findById(2L)).thenReturn(Optional.of(b));
        when(blockierungRepository.existsByBlockierenderAndBlockierter(a, b))
                .thenReturn(false);

        service.blockiere(1L, 2L);

        ArgumentCaptor<Blockierung> gespeichert = ArgumentCaptor.forClass(Blockierung.class);
        verify(blockierungRepository).save(gespeichert.capture());
        assertSame(a, gespeichert.getValue().getBlockierender());
        assertSame(b, gespeichert.getValue().getBlockierter());
    }

    @Test
    void blockiereLegtNichtsAnWennSchonBlockiert() {
        User a = new User();
        User b = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));
        when(userRepository.findById(2L)).thenReturn(Optional.of(b));
        when(blockierungRepository.existsByBlockierenderAndBlockierter(a, b))
                .thenReturn(true);

        service.blockiere(1L, 2L);

        verify(blockierungRepository, never()).save(any());
    }

    @Test
    void blockiereLehntZweiGleicheNutzerAb() {
        assertThrows(IllegalArgumentException.class, () -> service.blockiere(1L, 1L));
        verifyNoInteractions(userRepository, blockierungRepository);
    }

    @Test
    void blockiereLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.blockiere(null, 2L));
        assertThrows(IllegalArgumentException.class, () -> service.blockiere(1L, null));
        verifyNoInteractions(userRepository, blockierungRepository);
    }

    @Test
    void blockiereWirftBeiUnbekanntemNutzer() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.blockiere(1L, 2L));
        verify(blockierungRepository, never()).save(any());
    }

    // ---------- blockierungAufheben ----------

    @Test
    void blockierungAufhebenLoeschtInDerUebergebenenRichtung() {
        User a = new User();
        User b = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));
        when(userRepository.findById(2L)).thenReturn(Optional.of(b));

        service.blockierungAufheben(1L, 2L);

        verify(blockierungRepository).deleteByBlockierenderAndBlockierter(a, b);
    }

    @Test
    void blockierungAufhebenLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.blockierungAufheben(null, 2L));
        verifyNoInteractions(userRepository, blockierungRepository);
    }

    // ---------- Prüfungen ----------

    @Test
    void blockiertEinerVonBeidenPrueftBeideRichtungen() {
        User a = new User();
        User b = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));
        when(userRepository.findById(2L)).thenReturn(Optional.of(b));
        when(blockierungRepository
                .existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(a, b, b, a))
                .thenReturn(true);

        org.junit.jupiter.api.Assertions.assertTrue(service.blockiertEinerVonBeiden(1L, 2L));

        verify(blockierungRepository)
                .existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(a, b, b, a);
    }

    @Test
    void hatSelbstBlockiertPrueftNurEineRichtung() {
        User a = new User();
        User b = new User();
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));
        when(userRepository.findById(2L)).thenReturn(Optional.of(b));
        when(blockierungRepository.existsByBlockierenderAndBlockierter(a, b))
                .thenReturn(false);

        org.junit.jupiter.api.Assertions.assertFalse(service.hatSelbstBlockiert(1L, 2L));

        verify(blockierungRepository).existsByBlockierenderAndBlockierter(a, b);
        verify(blockierungRepository, never())
                .existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(any(), any(), any(), any());
    }
}
