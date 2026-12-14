package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.StummschaltungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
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
 * Testet den {@link StummschaltungService}: das Umschalten als Kernfunktion
 * sowie die beiden Prüfungen. Beim Umschalten wird geprüft, dass ein zweiter
 * Aufruf die Stummschaltung wieder entfernt.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class StummschaltungServiceTest {
    @Mock
    private StummschaltungRepository stummschaltungRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private StummschaltungService service;

    // ---------- umschalten ----------

    @Test
    void umschaltenLegtBeiFehlenderStummschaltungEineAnUndLiefertTrue() {
        when(stummschaltungRepository.findByNutzer_IdAndFreund_Id(1L, 2L))
                .thenReturn(Optional.empty());

        boolean ergebnis = service.umschalten(1L, 2L);

        assertTrue(ergebnis, "Der erste Klick schaltet stumm");
        ArgumentCaptor<Stummschaltung> gespeichert =
                ArgumentCaptor.forClass(Stummschaltung.class);
        verify(stummschaltungRepository).save(gespeichert.capture());
    }

    @Test
    void umschaltenEntferntEineVorhandeneStummschaltungUndLiefertFalse() {
        Stummschaltung vorhanden = new Stummschaltung(new User(), new User());
        when(stummschaltungRepository.findByNutzer_IdAndFreund_Id(1L, 2L))
                .thenReturn(Optional.of(vorhanden));

        boolean ergebnis = service.umschalten(1L, 2L);

        assertFalse(ergebnis, "Der zweite Klick hebt die Stummschaltung auf");
        verify(stummschaltungRepository).delete(vorhanden);
        verify(stummschaltungRepository, never()).save(any());
    }

    @Test
    void umschaltenLehntSelbststummschaltungAb() {
        assertThrows(IllegalArgumentException.class, () -> service.umschalten(1L, 1L));
        verifyNoInteractions(stummschaltungRepository, userRepository);
    }

    @Test
    void umschaltenLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.umschalten(null, 2L));
        assertThrows(IllegalArgumentException.class, () -> service.umschalten(1L, null));
        verifyNoInteractions(stummschaltungRepository, userRepository);
    }

    // ---------- Prüfungen ----------

    @Test
    void istStummgeschaltetReichtDieIdsDurch() {
        when(stummschaltungRepository.existsByNutzer_IdAndFreund_Id(1L, 2L))
                .thenReturn(true);

        assertTrue(service.istStummgeschaltet(1L, 2L));
    }

    @Test
    void istStummgeschaltetLiefertFalseBeiFehlenderId() {
        assertFalse(service.istStummgeschaltet(null, 2L));
        assertFalse(service.istStummgeschaltet(1L, null));
        verifyNoInteractions(stummschaltungRepository);
    }

    @Test
    void stummgeschalteteIdsLiefertDieMengeDesRepositories() {
        Set<Long> erwartet = Set.of(2L, 3L);
        when(stummschaltungRepository.findeStummgeschalteteIds(1L, List.of(2L, 3L)))
                .thenReturn(erwartet);

        assertEquals(erwartet, service.stummgeschalteteIds(1L, List.of(2L, 3L)));
    }

    @Test
    void stummgeschalteteIdsFragtBeiLeererListeNichtDieDatenbank() {
        assertTrue(service.stummgeschalteteIds(1L, List.of()).isEmpty());
        assertTrue(service.stummgeschalteteIds(null, List.of(2L)).isEmpty());

        verify(stummschaltungRepository, never())
                .findeStummgeschalteteIds(anyLong(), anyCollection());
    }

    @Test
    void hatStummschaltungenReichtDurch() {
        when(stummschaltungRepository.existsByNutzer_Id(1L)).thenReturn(true);

        assertTrue(service.hatStummschaltungen(1L));
        assertFalse(service.hatStummschaltungen(null));
    }
}
