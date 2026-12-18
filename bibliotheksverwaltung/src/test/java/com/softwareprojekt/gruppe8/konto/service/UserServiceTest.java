package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.NewsEntryRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.RegalRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsfeedbackRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.BlockierungRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.StummschaltungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufbewertungRepository;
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
 * Testet den UserService, Fokus liegt auf der Reihenfolge der Löschung:
 * Erst werden alle abhängigen Datensätze entfernt, danach der Nutzer selbst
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
    private EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository;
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
    private KaufRepository kaufRepository;
    @Mock
    private KaufbewertungRepository kaufbewertungRepository;
    @Mock
    private NachrichtRepository nachrichtRepository;
    @Mock
    private BlockierungRepository blockierungRepository;
    @Mock
    private StummschaltungRepository stummschaltungRepository;
    @Mock
    private BibliothekseintragRepository bibliothekseintragRepository;
    @Mock
    private RegalRepository regalRepository;
    @Mock
    private WunschlisteneintragRepository wunschlisteneintragRepository;
    @Mock
    private CommentLikeRepository commentLikeRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private NewsEntryRepository newsEntryRepository;
    @Mock
    private RolleRepository rolleRepository;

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

        userService.sperren(1L, 99L);
        assertTrue(user.isGesperrt());

        userService.entsperren(1L);
        assertFalse(user.isGesperrt());
    }

    @Test
    void sperrenWirftBeiUnbekannterIdUndBeiNull() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.sperren(99L, 1L));
        assertThrows(IllegalArgumentException.class, () -> userService.sperren(null, 1L));
    }

    @Test
    void sperrenSichSelbstIstNichtErlaubt() {
        assertThrows(IllegalStateException.class,
                () -> userService.sperren(5L, 5L));

        verifyNoInteractions(repository);
    }

    @Test
    void zumAdminErnennenSetztDieAdminRolle() {
        User user = new User();
        user.setRolle(new Rolle(RoleType.USER, "Nutzer"));
        Rolle adminRolle = new Rolle(RoleType.ADMIN, "Admin");
        when(repository.findById(10L)).thenReturn(Optional.of(user));
        when(rolleRepository.findByName(RoleType.ADMIN)).thenReturn(Optional.of(adminRolle));

        userService.zumAdminErnennen(10L);

        assertSame(adminRolle, user.getRolle());
    }

    @Test
    void zumAdminErnennenTutNichtsWennNutzerSchonAdminIst() {
        User user = new User();
        user.setRolle(new Rolle(RoleType.ADMIN, "Admin"));
        when(repository.findById(11L)).thenReturn(Optional.of(user));

        userService.zumAdminErnennen(11L);

        verifyNoInteractions(rolleRepository);
    }

    @Test
    void zumAdminErnennenWirftWennAdminRolleFehlt() {
        User user = new User();
        user.setRolle(new Rolle(RoleType.USER, "Nutzer"));
        when(repository.findById(12L)).thenReturn(Optional.of(user));
        when(rolleRepository.findByName(RoleType.ADMIN)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class, () -> userService.zumAdminErnennen(12L));
    }

    @Test
    void zumAdminErnennenWirftBeiUnbekanntemNutzer() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userService.zumAdminErnennen(404L));
        verifyNoInteractions(rolleRepository);
    }

    @Test
    void adminRechteEntziehenSetztUserRolle() {
        User user = new User();
        user.setRolle(new Rolle(RoleType.ADMIN, "Admin"));
        Rolle userRolle = new Rolle(RoleType.USER, "Nutzer");
        when(repository.findById(20L)).thenReturn(Optional.of(user));
        when(rolleRepository.findByName(RoleType.USER))
                .thenReturn(Optional.of(userRolle));

        userService.adminRechteEntziehen(20L, 1L);

        assertSame(userRolle, user.getRolle());
    }

    @Test
    void adminRechteEntziehenTutNichtsBeiNormalemNutzer() {
        User user = new User();
        Rolle userRolle = new Rolle(RoleType.USER, "Nutzer");
        user.setRolle(userRolle);
        when(repository.findById(22L)).thenReturn(Optional.of(user));

        userService.adminRechteEntziehen(22L, 1L);

        assertSame(userRolle, user.getRolle());
        verifyNoInteractions(rolleRepository);
    }

    @Test
    void adminRechteEntziehenBeiSichSelbstIstNichtErlaubt() {
        assertThrows(IllegalStateException.class,
                () -> userService.adminRechteEntziehen(20L, 20L));

        verifyNoInteractions(repository, rolleRepository);
    }

    @Test
    void istAdminPrueftDieRolle() {
        User admin = new User();
        admin.setRolle(new Rolle(RoleType.ADMIN, "Admin"));
        User normal = new User();
        normal.setRolle(new Rolle(RoleType.USER, "Nutzer"));
        when(repository.findById(1L)).thenReturn(Optional.of(admin));
        when(repository.findById(2L)).thenReturn(Optional.of(normal));
        when(repository.findById(3L)).thenReturn(Optional.empty());

        assertTrue(userService.istAdmin(1L));
        assertFalse(userService.istAdmin(2L));
        assertFalse(userService.istAdmin(3L));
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

        userService.delete(3L, 99L);

        verify(repository).delete(user);
    }

    @Test
    void deleteSichSelbstIstNichtErlaubt() {
        assertThrows(IllegalStateException.class,
                () -> userService.delete(5L, 5L));

        verify(repository, never()).delete(any(User.class));
    }

    @Test
    void eigenesKontoLoeschenLoeschtAuchAlsAdmin() {
        User user = new User();
        when(repository.findById(8L)).thenReturn(Optional.of(user));

        userService.eigenesKontoLoeschen(8L);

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
