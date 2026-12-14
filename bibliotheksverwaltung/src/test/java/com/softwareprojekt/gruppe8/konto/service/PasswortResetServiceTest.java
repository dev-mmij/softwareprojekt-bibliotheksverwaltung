package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.PasswortResetCode;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Testet den {@link PasswortResetService} mit Mocks. Geprüft werden das Erzeugen
 * und Versenden des Codes, das Zählen von Fehlversuchen, die Gültigkeit des Codes
 * und das Setzen des neuen Passworts.
 *
 * @author ...
 */
@ExtendWith(MockitoExtension.class)
class PasswortResetServiceTest {
    private static final String EMAIL = "reset@example.com";

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswortResetCodeRepository codeRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JavaMailSender mailSender;

    private PasswortResetService service;

    @BeforeEach
    void setUp() {
        service = new PasswortResetService(
                userRepository, codeRepository, passwordEncoder, mailSender, "absender@readly.de");
    }

    private User nutzer() {
        User user = new User();
        user.setEmail(EMAIL);
        user.setHashedPassword("altesHash");
        return user;
    }

    private PasswortResetCode gueltigerCode(User user) {
        PasswortResetCode code = new PasswortResetCode();
        code.setUser(user);
        code.setCodeHash("codeHash");
        code.setAblaufZeit(Instant.now().plusSeconds(600));
        return code;
    }

    /** Lässt Nutzer und aktiven Code über die Repositories auffindbar sein. */
    private void codeVorhanden(User user, PasswortResetCode code) {
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(codeRepository.findFirstByUserAndVerwendetFalseOrderByIdDesc(user))
                .thenReturn(Optional.of(code));
    }

    @Test
    void codeAnfordernMachtBeiUnbekannterEmailNichts() {
        when(userRepository.findByEmailIgnoreCase("unbekannt@example.com"))
                .thenReturn(Optional.empty());

        service.codeAnfordern("unbekannt@example.com");

        verifyNoInteractions(codeRepository, mailSender);
    }

    @Test
    void codeAnfordernIgnoriertLeereEingaben() {
        service.codeAnfordern(null);
        service.codeAnfordern("   ");

        verifyNoInteractions(userRepository, codeRepository, mailSender);
    }

    @Test
    void codeAnfordernSpeichertHashUndVersendetSechsstelligenCode() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(any())).thenReturn("gehashterCode");

        service.codeAnfordern("  " + EMAIL + "  ");

        verify(codeRepository).loescheAlleVon(user);

        ArgumentCaptor<PasswortResetCode> gespeichert = ArgumentCaptor.forClass(PasswortResetCode.class);
        verify(codeRepository).save(gespeichert.capture());
        assertEquals("gehashterCode", gespeichert.getValue().getCodeHash());
        assertEquals(user, gespeichert.getValue().getUser());
        assertFalse(gespeichert.getValue().istAbgelaufen());

        ArgumentCaptor<SimpleMailMessage> mail = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mail.capture());
        assertEquals("absender@readly.de", mail.getValue().getFrom());
        assertEquals(EMAIL, mail.getValue().getTo()[0]);
        assertTrue(mail.getValue().getText().matches("(?s).*\\n\\d{6}\\n.*"),
                "Die Mail muss einen sechsstelligen Code enthalten");
    }

    @Test
    void codeAnfordernWirftWennMailNichtGesendetWerdenKann() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(passwordEncoder.encode(any())).thenReturn("hash");
        doThrow(new MailSendException("kaputt")).when(mailSender).send(any(SimpleMailMessage.class));

        assertThrows(IllegalStateException.class, () -> service.codeAnfordern(EMAIL));
    }

    @Test
    void codePruefenAkzeptiertRichtigenCode() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        codeVorhanden(user, code);
        when(passwordEncoder.matches("123456", "codeHash")).thenReturn(true);

        assertTrue(service.codePruefen(EMAIL, " 123456 "));
        assertEquals(0, code.getFehlversuche());
    }

    @Test
    void codePruefenLiefertFalseBeiUnbekannterEmail() {
        when(userRepository.findByEmailIgnoreCase("unbekannt@example.com"))
                .thenReturn(Optional.empty());

        assertFalse(service.codePruefen("unbekannt@example.com", "123456"));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void codePruefenLiefertFalseWennKeinCodeVorhandenIst() {
        User user = nutzer();
        when(userRepository.findByEmailIgnoreCase(EMAIL)).thenReturn(Optional.of(user));
        when(codeRepository.findFirstByUserAndVerwendetFalseOrderByIdDesc(user))
                .thenReturn(Optional.empty());

        assertFalse(service.codePruefen(EMAIL, "123456"));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void codePruefenZaehltFehlversuche() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        codeVorhanden(user, code);
        when(passwordEncoder.matches("000000", "codeHash")).thenReturn(false);

        assertFalse(service.codePruefen(EMAIL, "000000"));
        assertEquals(1, code.getFehlversuche());
    }

    @Test
    void codePruefenLehntNullCodeAbUndZaehltFehlversuch() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        codeVorhanden(user, code);

        assertFalse(service.codePruefen(EMAIL, null));
        assertEquals(1, code.getFehlversuche());
    }

    @Test
    void codePruefenLehntAbgelaufenenCodeAb() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        code.setAblaufZeit(Instant.now().minusSeconds(1));
        codeVorhanden(user, code);

        assertFalse(service.codePruefen(EMAIL, "123456"));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void codePruefenSperrtNachFuenfFehlversuchen() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        for (int i = 0; i < 5; i++) {
            code.erhoeheFehlversuche();
        }
        codeVorhanden(user, code);

        // Selbst der richtige Code hilft nach 5 Fehlversuchen nicht mehr
        assertFalse(service.codePruefen(EMAIL, "123456"));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void passwortSetzenLehntZuKurzesPasswortAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortSetzen(EMAIL, "123456", "kurz"));
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortSetzen(EMAIL, "123456", null));

        verifyNoInteractions(userRepository, codeRepository);
    }

    @Test
    void passwortSetzenLehntSiebenZeichenAb() {
        assertThrows(IllegalArgumentException.class,
                () -> service.passwortSetzen(EMAIL, "123456", "1234567"));

        verifyNoInteractions(userRepository, codeRepository);
    }

    @Test
    void passwortSetzenAkzeptiertGenauAchtZeichen() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        codeVorhanden(user, code);
        when(passwordEncoder.matches("123456", "codeHash")).thenReturn(true);
        when(passwordEncoder.encode("12345678")).thenReturn("neuerHash");

        service.passwortSetzen(EMAIL, "123456", "12345678");

        assertEquals("neuerHash", user.getHashedPassword());
        assertTrue(code.isVerwendet());
    }

    @Test
    void passwortSetzenWirftBeiFalschemCode() {
        User user = nutzer();
        codeVorhanden(user, gueltigerCode(user));
        when(passwordEncoder.matches("000000", "codeHash")).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> service.passwortSetzen(EMAIL, "000000", "langesPasswort"));
        assertEquals("altesHash", user.getHashedPassword());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void passwortSetzenSetztNeuesPasswortUndEntwertetDenCode() {
        User user = nutzer();
        PasswortResetCode code = gueltigerCode(user);
        codeVorhanden(user, code);
        when(passwordEncoder.matches("123456", "codeHash")).thenReturn(true);
        when(passwordEncoder.encode("langesPasswort")).thenReturn("neuerHash");

        service.passwortSetzen(EMAIL, "123456", "langesPasswort");

        assertEquals("neuerHash", user.getHashedPassword());
        assertTrue(code.isVerwendet());
    }
}
