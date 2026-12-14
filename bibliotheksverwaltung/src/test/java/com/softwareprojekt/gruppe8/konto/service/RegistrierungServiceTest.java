package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link RegistrierungService}: das Anlegen eines neuen Kontos mit
 * der Standardrolle USER sowie die Prüfungen, die eine Registrierung
 * verhindern. Die Wiederholung des Passworts wird im Service geprüft.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class RegistrierungServiceTest {
    private static final String PASSWORT = "geheimesPasswort";

    @Mock
    private UserRepository userRepository;
    @Mock
    private RolleRepository rolleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private RegistrierungService service;

    @BeforeEach
    void setUp() {
        service = new RegistrierungService(userRepository, rolleRepository, passwordEncoder);
    }

    /** Stellt eine vorhandene USER-Rolle bereit. */
    private Rolle userRolle() {
        return new Rolle(RoleType.USER, "Nutzer");
    }

    /** Erlaubt eine erfolgreiche Registrierung und liefert die Nutzerrolle. */
    private Rolle erfolgreicheRegistrierungMoeglich() {
        Rolle rolle = userRolle();
        when(userRepository.existsByEmail("max@example.com")).thenReturn(false);
        when(rolleRepository.findByName(RoleType.USER)).thenReturn(Optional.of(rolle));
        when(passwordEncoder.encode(PASSWORT)).thenReturn("hash");
        return rolle;
    }

    // ---------- positiver Fall ----------

    @Test
    void registrierenLegtNutzerMitKleingeschriebenerEmailUndGehashtemPasswortAn() {
        Rolle rolle = erfolgreicheRegistrierungMoeglich();

        service.registrieren("  MAX@Example.COM  ", PASSWORT, PASSWORT);

        ArgumentCaptor<User> gespeichert = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(gespeichert.capture());
        assertEquals("max@example.com", gespeichert.getValue().getEmail());
        assertEquals("hash", gespeichert.getValue().getHashedPassword());
        assertSame(rolle, gespeichert.getValue().getRolle());
    }

    @Test
    void registrierenPrueftDieExistenzMitDerBereinigtenEmail() {
        erfolgreicheRegistrierungMoeglich();

        service.registrieren("  Max@Example.com  ", PASSWORT, PASSWORT);

        verify(userRepository).existsByEmail("max@example.com");
    }

    @Test
    void registrierenAkzeptiertGenauAchtZeichen() {
        when(userRepository.existsByEmail("max@example.com")).thenReturn(false);
        when(rolleRepository.findByName(RoleType.USER)).thenReturn(Optional.of(userRolle()));
        when(passwordEncoder.encode("12345678")).thenReturn("hash");

        service.registrieren("max@example.com", "12345678", "12345678");

        verify(userRepository).save(any());
    }

    // ---------- Wiederholung des Passworts ----------

    @Test
    void registrierenLehntAbweichendeWiederholungAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("max@example.com", PASSWORT, "anderesPasswort"));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    @Test
    void registrierenPrueftDieWiederholungVorAllenAnderenPruefungen() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren(null, PASSWORT, "anderesPasswort"));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    @Test
    void registrierenLehntFehlendeWiederholungAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("max@example.com", PASSWORT, null));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    @Test
    void registrierenLehntFehlendesPasswortAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("max@example.com", null, null));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    // ---------- weitere ablehnende Fälle ----------

    @Test
    void registrierenLehntLeereEmailAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren(null, PASSWORT, PASSWORT));
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("   ", PASSWORT, PASSWORT));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    @Test
    void registrierenLehntZuKurzesPasswortAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("max@example.com", "1234567", "1234567"));

        verifyNoInteractions(userRepository, rolleRepository, passwordEncoder);
    }

    @Test
    void registrierenLehntBereitsVergebeneEmailAb() {
        when(userRepository.existsByEmail("max@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.registrieren("max@example.com", PASSWORT, PASSWORT));

        verify(rolleRepository, never()).findByName(any());
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(anyString());
    }

    @Test
    void registrierenWirftWennDieStandardrolleFehlt() {
        when(userRepository.existsByEmail("max@example.com")).thenReturn(false);
        when(rolleRepository.findByName(RoleType.USER)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.registrieren("max@example.com", PASSWORT, PASSWORT));

        verify(userRepository, never()).save(any());
    }
}
