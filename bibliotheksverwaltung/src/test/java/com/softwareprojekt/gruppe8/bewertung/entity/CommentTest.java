package com.softwareprojekt.gruppe8.bewertung.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die Validierung und die Standardwerte von Comment.
 *
 * @author Moritz Rohla
 */
class CommentTest {

    @Test
    void neuerKommentar_istStandardmaessigSichtbar() {
        assertEquals(Comment.Status.VISIBLE, new Comment().getStatus());
    }

    @Test
    void setText_gueltigerText_wirdGespeichert() {
        Comment comment = new Comment();
        comment.setText("Tolles Buch");
        assertEquals("Tolles Buch", comment.getText());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   "})
    void setText_leererText_wirftException(String text) {
        Comment comment = new Comment();
        assertThrows(IllegalArgumentException.class, () -> comment.setText(text));
    }

    @Test
    void setStatus_null_wirftException() {
        Comment comment = new Comment();
        assertThrows(IllegalArgumentException.class, () -> comment.setStatus(null));
    }
}