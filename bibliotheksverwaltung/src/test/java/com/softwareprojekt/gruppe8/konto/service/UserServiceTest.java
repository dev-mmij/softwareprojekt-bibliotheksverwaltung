package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link UserService} als reinen Unit-Test mit Mocks. Der Fokus liegt
 * auf der Reihenfolge der Löschung: Erst werden alle abhängigen Datensätze
 * entfernt, danach der Nutzer selbst.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository repository;
    @Mock
    private PasswortResetService passwortResetService;
    @Mock
    private EmpfehlungRepository empfehlungRepository;
    @Mock
    private AutorFollowRepository autorFollowRepository;
    @Mock
    private PasswortResetCodeRepository passwortResetCodeRepository;
    @Mock
    private FreundschaftRepository freundschaftRepository;
    @Mock
    private FreundschaftsanfrageRepository freundschaftsanfrageRepository;
    @Mock
    private AngebotRepository angebotRepository;
    @Mock
    private NachrichtRepository nachrichtRepository;

    @InjectMocks
    private UserService userService;

    private User nutzerMitEmail(String email) {
        User user = new User();
        user.setEmail(email);
        return user;
    }

    @Test
    void findeNachEmailTrimmtDieEingabe() {
        User user = nutzerMitEmail("a@example.com");
        when(repository.findByEmailIgnoreCase("a@example.com")).thenReturn(Optional.of(user));

        assertSame(user, userService.findeNachEmail("  a@example.com  ").orElseThrow());
    }

    @Test
    void findeNachEmailLiefertLeerBeiUnbekannterAdresse() {
        when(repository.findByEmailIgnoreCase("unbekannt@example.com"))
                .thenReturn(Optional.empty());

        assertFalse(userService.findeNachEmail("unbekannt@example.com").isPresent());
    }

    @Test
    void findeNachEmailFragtBeiLeererEingabeNichtDieDatenbank() {
        assertFalse(userService.findeNachEmail(null).isPresent());
        assertFalse(userService.findeNachEmail("").isPresent());
        assertFalse(userService.findeNachEmail("   ").isPresent());

        verifyNoInteractions(repository);
    }

    @Test
    void findeMitProfilNachEmailLiefertDasGleicheWieFindeNachEmail() {
        User user = nutzerMitEmail("b@example.com");
        when(repository.findByEmailIgnoreCase("b@example.com")).thenReturn(Optional.of(user));

        assertSame(user, userService.findeMitProfilNachEmail("b@example.com").orElseThrow());
    }

    @Test
    void getUndSaveDelegierenAnDasRepository() {
        User user = new User();
        when(repository.findById(5L)).thenReturn(Optional.of(user));
        when(repository.save(user)).thenReturn(user);

        assertSame(user, userService.get(5L).orElseThrow());
        assertSame(user, userService.save(user));
    }

    @Test
    void countGibtDieAnzahlAusDemRepositoryZurueck() {
        when(repository.count()).thenReturn(42L);

        assertEquals(42, userService.count());
    }

    @Test
    void listReichtDieSeiteDurch() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<User> seite = new PageImpl<>(List.of(new User()));
        when(repository.findAll(pageable)).thenReturn(seite);

        assertSame(seite, userService.list(pageable));
    }

    @Test
    void listMitFilterReichtSpecificationUndSeiteDurch() {
        Pageable pageable = PageRequest.of(0, 10);
        Specification<User> filter = (root, query, cb) -> cb.conjunction();
        Page<User> seite = new PageImpl<>(List.of(new User()));
        when(repository.findAll(filter, pageable)).thenReturn(seite);

        assertSame(seite, userService.list(pageable, filter));
    }

    @Test
    void sperrenUndEntsperrenSetzenDasFlag() {
        User user = new User();
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        userService.sperren(1L);
        assertTrue(user.isGesperrt());

        userService.entsperren(1L);
        assertFalse(user.isGesperrt());
    }

    @Test
    void sperrenWirftBeiUnbekannterIdUndBeiNull() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.sperren(99L));
        assertThrows(IllegalArgumentException.class, () -> userService.sperren(null));
    }

    @Test
    void passwortZuruecksetzenFordertCodeFuerDieEmailDesNutzersAn() {
        when(repository.findById(1L)).thenReturn(Optional.of(nutzerMitEmail("reset@example.com")));

        userService.passwortZuruecksetzen(1L);

        verify(passwortResetService).codeAnfordern("reset@example.com");
    }

    @Test
    void loeschenEntferntErstAbhaengigeDatenUndDannDenNutzer() {
        User user = new User();
        when(repository.findById(7L)).thenReturn(Optional.of(user));

        userService.loeschen(7L);

        InOrder reihenfolge = inOrder(
                empfehlungRepository, autorFollowRepository, passwortResetCodeRepository,
                freundschaftRepository, freundschaftsanfrageRepository,
                angebotRepository, nachrichtRepository, repository);
        reihenfolge.verify(empfehlungRepository).deleteAllByBenutzer(user);
        reihenfolge.verify(autorFollowRepository).deleteAllByUser_Id(7L);
        reihenfolge.verify(passwortResetCodeRepository).loescheAlleVon(user);
        reihenfolge.verify(freundschaftRepository).loescheAlleVonNutzer(7L);
        reihenfolge.verify(freundschaftsanfrageRepository).loescheAlleVonNutzer(7L);
        reihenfolge.verify(angebotRepository).loescheAlleVonVerkaeufer(7L);
        reihenfolge.verify(nachrichtRepository).loescheAlleVonNutzer(7L);
        reihenfolge.verify(repository).delete(user);
    }

    @Test
    void deleteLeitetAufLoeschenWeiter() {
        User user = new User();
        when(repository.findById(3L)).thenReturn(Optional.of(user));

        userService.delete(3L);

        verify(repository).delete(user);
    }

    @Test
    void loeschenBeiUnbekanntemNutzerLoeschtNichts() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.loeschen(404L));

        verify(repository, never()).delete(any(User.class));
        verifyNoInteractions(empfehlungRepository, autorFollowRepository,
                passwortResetCodeRepository, freundschaftRepository,
                freundschaftsanfrageRepository, angebotRepository, nachrichtRepository);
    }
}
