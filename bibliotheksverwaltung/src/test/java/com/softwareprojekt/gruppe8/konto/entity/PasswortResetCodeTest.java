package com.softwareprojekt.gruppe8.konto.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Testet {@link PasswortResetCode}: Standardwerte, Fehlversuchszähler und die
 * Ablaufprüfung.
 *
 * @author ...
 */
class PasswortResetCodeTest {
    @Test
    void neuerCodeIstUnbenutztUndOhneFehlversuche() {
        PasswortResetCode code = new PasswortResetCode();

        assertFalse(code.isVerwendet());
        assertEquals(0, code.getFehlversuche());
    }

    @Test
    void erhoeheFehlversucheZaehltHoch() {
        PasswortResetCode code = new PasswortResetCode();

        code.erhoeheFehlversuche();
        code.erhoeheFehlversuche();

        assertEquals(2, code.getFehlversuche());
    }

    @Test
    void codeInDerZukunftIstNichtAbgelaufen() {
        PasswortResetCode code = new PasswortResetCode();
        code.setAblaufZeit(Instant.now().plusSeconds(60));

        assertFalse(code.istAbgelaufen());
    }

    @Test
    void codeInDerVergangenheitIstAbgelaufen() {
        PasswortResetCode code = new PasswortResetCode();
        code.setAblaufZeit(Instant.now().minusSeconds(1));

        assertTrue(code.istAbgelaufen());
    }

    @Test
    void getterUndSetterSpiegelnDieWerte() {
        PasswortResetCode code = new PasswortResetCode();
        User user = new User();

        code.setUser(user);
        code.setCodeHash("hash");
        code.setVerwendet(true);

        assertSame(user, code.getUser());
        assertEquals("hash", code.getCodeHash());
        assertTrue(code.isVerwendet());
    }
}
