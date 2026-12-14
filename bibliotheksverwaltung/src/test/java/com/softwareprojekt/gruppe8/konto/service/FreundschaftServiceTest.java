package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyLong;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link FreundschaftService} an den Stellen, an denen Regeln
 * durchgesetzt werden: Anfrage senden, annehmen, ablehnen, zurückziehen und
 * Freund entfernen. Die Anzeige-Methoden werden nur auf ihre Randfälle geprüft.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class FreundschaftServiceTest {
    @Mock
    private FreundschaftRepository freundschaftRepository;
    @Mock
    private FreundschaftsanfrageRepository anfrageRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NachrichtService nachrichtService;
    @Mock
    private StummschaltungService stummschaltungService;

    @InjectMocks
    private FreundschaftService service;

    private User nutzerMitId(Long id) {
        User user = new User();
        // Die ID wird von der Datenbank vergeben; in den Tests setzen wir sie
        // über Reflection, weil User keinen Setter dafür hat.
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

    // ---------- sendeAnfrage ----------

    @Test
    void sendeAnfrageLegtEineOffeneAnfrageMitZeitpunktAn() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        when(freundschaftRepository
                .existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(absender, empfaenger, empfaenger, absender))
                .thenReturn(false);
        when(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                absender, empfaenger, Anfragestatus.AUSSTEHEND)).thenReturn(false);
        when(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                empfaenger, absender, Anfragestatus.AUSSTEHEND)).thenReturn(false);
        when(anfrageRepository.save(any(Freundschaftsanfrage.class)))
                .thenAnswer(i -> i.getArgument(0));

        service.sendeAnfrage(absender, empfaenger);

        ArgumentCaptor<Freundschaftsanfrage> gespeichert =
                ArgumentCaptor.forClass(Freundschaftsanfrage.class);
        verify(anfrageRepository).save(gespeichert.capture());
        assertSame(absender, gespeichert.getValue().getAbsender());
        assertSame(empfaenger, gespeichert.getValue().getEmpfaenger());
        assertEquals(Anfragestatus.AUSSTEHEND, gespeichert.getValue().getStatus());
        assertNotNull(gespeichert.getValue().getAnfragedatum());
    }

    @Test
    void sendeAnfrageLehntSelbstanfrageAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sendeAnfrage(nutzerMitId(1L), nutzerMitId(1L)));
        verify(anfrageRepository, never()).save(any());
    }

    @Test
    void sendeAnfrageLehntFehlendeNutzerAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.sendeAnfrage(null, nutzerMitId(2L)));
        verify(anfrageRepository, never()).save(any());
    }

    @Test
    void sendeAnfrageLehntBestehendeFreundschaftAb() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        when(freundschaftRepository
                .existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(absender, empfaenger, empfaenger, absender))
                .thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.sendeAnfrage(absender, empfaenger));
        verify(anfrageRepository, never()).save(any());
    }

    @Test
    void sendeAnfrageLehntOffeneAnfrageInBeideRichtungenAb() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        when(freundschaftRepository
                .existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(absender, empfaenger, empfaenger, absender))
                .thenReturn(false);
        // Die Gegenrichtung ist bereits offen
        when(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                absender, empfaenger, Anfragestatus.AUSSTEHEND)).thenReturn(false);
        when(anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                empfaenger, absender, Anfragestatus.AUSSTEHEND)).thenReturn(true);

        assertThrows(IllegalStateException.class,
                () -> service.sendeAnfrage(absender, empfaenger));
        verify(anfrageRepository, never()).save(any());
    }

    // ---------- akzeptiereAnfrage ----------

    @Test
    void akzeptiereAnfrageSetztDenStatusUndLegtDieFreundschaftAn() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));
        when(freundschaftRepository.save(any(Freundschaft.class)))
                .thenAnswer(i -> i.getArgument(0));

        service.akzeptiereAnfrage(10L, empfaenger);

        assertEquals(Anfragestatus.ANGENOMMEN, anfrage.getStatus());
        verify(anfrageRepository).save(anfrage);

        ArgumentCaptor<Freundschaft> freundschaft =
                ArgumentCaptor.forClass(Freundschaft.class);
        verify(freundschaftRepository).save(freundschaft.capture());
        assertSame(absender, freundschaft.getValue().getNutzer1());
        assertSame(empfaenger, freundschaft.getValue().getNutzer2());
    }

    @Test
    void akzeptiereAnfrageLehntFremdenNutzerAb() {
        User absender = nutzerMitId(1L);
        User empfaenger = nutzerMitId(2L);
        User dritter = nutzerMitId(3L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        assertThrows(IllegalStateException.class,
                () -> service.akzeptiereAnfrage(10L, dritter));
        verify(anfrageRepository, never()).save(any());
        verify(freundschaftRepository, never()).save(any());
    }

    @Test
    void akzeptiereAnfrageLehntBereitsBearbeiteteAnfrageAb() {
        User empfaenger = nutzerMitId(2L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(nutzerMitId(1L));
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.ABGELEHNT);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        assertThrows(IllegalStateException.class,
                () -> service.akzeptiereAnfrage(10L, empfaenger));
        verify(freundschaftRepository, never()).save(any());
    }

    // ---------- lehneAnfrageAb ----------

    @Test
    void lehneAnfrageAbSetztAbgelehnt() {
        User empfaenger = nutzerMitId(2L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(nutzerMitId(1L));
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        service.lehneAnfrageAb(10L, empfaenger);

        assertEquals(Anfragestatus.ABGELEHNT, anfrage.getStatus());
        verify(anfrageRepository).save(anfrage);
    }

    @Test
    void lehneAnfrageAbLehntFremdenNutzerAb() {
        User empfaenger = nutzerMitId(2L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(nutzerMitId(1L));
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        assertThrows(IllegalStateException.class,
                () -> service.lehneAnfrageAb(10L, nutzerMitId(3L)));
        verify(anfrageRepository, never()).save(any());
    }

    // ---------- zieheAnfrageZurueck ----------

    @Test
    void zieheAnfrageZurueckLoeschtDieEigeneOffeneAnfrage() {
        User absender = nutzerMitId(1L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(nutzerMitId(2L));
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        service.zieheAnfrageZurueck(10L, absender);

        verify(anfrageRepository).delete(anfrage);
    }

    @Test
    void zieheAnfrageZurueckLehntNichtAbsenderAb() {
        User absender = nutzerMitId(1L);
        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(nutzerMitId(2L));
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        when(anfrageRepository.findById(10L)).thenReturn(Optional.of(anfrage));

        assertThrows(IllegalStateException.class,
                () -> service.zieheAnfrageZurueck(10L, nutzerMitId(2L)));
        verify(anfrageRepository, never()).delete(any());
    }

    // ---------- entferneFreund ----------

    @Test
    void entferneFreundLoeschtDieFreundschaft() {
        when(freundschaftRepository.loescheFreundschaft(1L, 2L)).thenReturn(1);

        service.entferneFreund(1L, 2L);

        verify(freundschaftRepository).loescheFreundschaft(1L, 2L);
    }

    @Test
    void entferneFreundWirftWennKeineFreundschaftExistiert() {
        when(freundschaftRepository.loescheFreundschaft(1L, 2L)).thenReturn(0);

        assertThrows(IllegalStateException.class, () -> service.entferneFreund(1L, 2L));
    }

    @Test
    void entferneFreundLehntSelbstentfernungAb() {
        assertThrows(IllegalArgumentException.class, () -> service.entferneFreund(1L, 1L));
        verify(freundschaftRepository, never()).loescheFreundschaft(any(), any());
    }

    @Test
    void entferneFreundLehntFehlendeIdAb() {
        assertThrows(IllegalArgumentException.class, () -> service.entferneFreund(null, 2L));
        assertThrows(IllegalArgumentException.class, () -> service.entferneFreund(1L, null));
        verify(freundschaftRepository, never()).loescheFreundschaft(any(), any());
    }

    // ---------- Anzeige-Methoden ----------

    @Test
    void findeAnfragenFuerAnzeigeLiefertLeerBeiNull() {
        org.junit.jupiter.api.Assertions.assertTrue(
                service.findeAnfragenFuerAnzeige(null, true).isEmpty());
    }

    @Test
    void zaehleOffeneAnfragenLiefertNullBeiNull() {
        assertEquals(0L, service.zaehleOffeneAnfragen(null, true));
    }

    @Test
    void findeFreundeFuerAnzeigeLiefertLeerBeiNull() {
        org.junit.jupiter.api.Assertions.assertTrue(
                service.findeFreundeFuerAnzeige(null).isEmpty());
    }

    @Test
    void findeFreundeFuerAnzeigeLiefertLeerBeiKeinenFreundschaften() {
        User user = nutzerMitId(1L);
        when(freundschaftRepository.findeMitProfil(user)).thenReturn(java.util.List.of());

        org.junit.jupiter.api.Assertions.assertTrue(
                service.findeFreundeFuerAnzeige(user).isEmpty());
        verify(nachrichtService, never())
                .zaehleUngeleseneProAbsender(anyLong(), anyCollection());
    }
}
