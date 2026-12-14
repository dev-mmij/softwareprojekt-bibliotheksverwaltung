package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link KontoeinstellungenService}: das Ändern von E-Mail und
 * Passwort sowie die Prüfungen, die eine Änderung verhindern.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class KontoeinstellungenServiceTest {
    private static final String EMAIL = "max@example.com";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    private KontoeinstellungenService service;

    @BeforeEach
    void setUp() {
        service = new KontoeinstellungenService(userRepository, passwordEncoder);
    }

    private User nutzer() {
        User user = new User();
        user.setEmail(EMAIL);
        user.setHashedPassword("alterHash");
        return user;
    }

    // ---------- emailAendern: positive Fälle ----------

    @Test
    void emailAendernSetztDieNeueAdresseInKleinschreibung() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("neu@example.com")).thenReturn(false);

        service.emailAendern("  MAX@Example.COM  ", "  Neu@Example.COM  ");

        assertEquals("neu@example.com", user.getEmail());
        verify(userRepository).save(user);
    }

    @Test
    void emailAendernTrimmtUndKleinschreibtDieAktuelleAdresse() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("neu@example.com")).thenReturn(false);

        service.emailAendern("  Max@Example.com  ", "neu@example.com");

        verify(userRepository).findByEmailIgnoreCase(EMAIL);
    }

    // ---------- emailAendern: ablehnende Fälle ----------

    @Test
    void emailAendernLehntLeereAktuelleAdresseAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern("   ", "neu@example.com"));
        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern(null, "neu@example.com"));

        verifyNoInteractions(userRepository);
    }

    @Test
    void emailAendernLehntLeereNeueAdresseAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern(EMAIL, "   "));
        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern(EMAIL, null));

        verifyNoInteractions(userRepository);
    }

    @Test
    void emailAendernLehntUnbekanntesKontoAb() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.emailAendern(EMAIL, "neu@example.com"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void emailAendernLehntDieEigeneAdresseAb() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern(EMAIL, "  MAX@example.com  "));
        verify(userRepository, never()).existsByEmail(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void emailAendernLehntBereitsVerwendeteAdresseAb() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("belegt@example.com")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.emailAendern(EMAIL, "belegt@example.com"));

        assertEquals(EMAIL, user.getEmail(), "Die alte Adresse muss erhalten bleiben");
        verify(userRepository, never()).save(any());
    }

    // ---------- passwortAendern: positive Fälle ----------

    @Test
    void passwortAendernSpeichertDenNeuenHash() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("altesPasswort", "alterHash")).thenReturn(true);
        when(passwordEncoder.encode("neuesPasswort")).thenReturn("neuerHash");

        service.passwortAendern(EMAIL, "altesPasswort", "neuesPasswort");

        assertEquals("neuerHash", user.getHashedPassword());
        verify(userRepository).save(user);
    }

    @Test
    void passwortAendernAkzeptiertGenauAchtZeichen() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("altesPasswort", "alterHash")).thenReturn(true);
        when(passwordEncoder.encode("12345678")).thenReturn("neuerHash");

        service.passwortAendern(EMAIL, "altesPasswort", "12345678");

        assertEquals("neuerHash", user.getHashedPassword());
    }

    @Test
    void passwortAendernTrimmtUndKleinschreibtDieEmail() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(true);
        when(passwordEncoder.encode(anyString())).thenReturn("neuerHash");

        service.passwortAendern("  MAX@Example.COM  ", "altesPasswort", "neuesPasswort");

        verify(userRepository).findByEmailIgnoreCase(EMAIL);
    }

    // ---------- passwortAendern: ablehnende Fälle ----------

    @Test
    void passwortAendernLehntFehlendesAltesPasswortAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortAendern(EMAIL, null, "neuesPasswort"));
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortAendern(EMAIL, "   ", "neuesPasswort"));

        verifyNoInteractions(userRepository);
    }

    @Test
    void passwortAendernLehntZuKurzesNeuesPasswortAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortAendern(EMAIL, "altesPasswort", null));
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortAendern(EMAIL, "altesPasswort", "1234567"));

        verifyNoInteractions(userRepository);
    }

    @Test
    void passwortAendernLehntUnbekanntesKontoAb() {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> service.passwortAendern(EMAIL, "altesPasswort", "neuesPasswort"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void passwortAendernLehntFalschesAktuellesPasswortAb() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("falsch", "alterHash")).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.passwortAendern(EMAIL, "falsch", "neuesPasswort"));

        assertEquals("alterHash", user.getHashedPassword());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }
}
