package com.softwareprojekt.gruppe8.katalog.util;

import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchAngabenCard;
import com.softwareprojekt.gruppe8.katalog.views.components.buchhochladen.BuchHochladenCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BuchUploadValidatorTest {

    private BuchUploadValidator validator;

    @Mock
    private BuchAngabenCard angabenCard;

    @Mock
    private BuchHochladenCard hochladenCard;

    @BeforeEach
    void setUp() {
        validator = new BuchUploadValidator();
    }

    private void mockGueltigeEingaben() {
        when(angabenCard.getTitel()).thenReturn("Der Name des Windes");
        when(angabenCard.getAutor()).thenReturn("Patrick Rothfuss");
        when(angabenCard.getGenre()).thenReturn("Fantasy");
        when(angabenCard.getKlappentext()).thenReturn("Eine fesselnde Geschichte.");
        when(angabenCard.getSprache()).thenReturn("Deutsch");
        when(angabenCard.getSeiten()).thenReturn(864);
        when(angabenCard.getIsbn()).thenReturn("978-3608938159");
        when(hochladenCard.hasFile()).thenReturn(true);
    }

    @Test
    void gibtValidZurueckWennAllePflichtfelderKorrektSind() {
        mockGueltigeEingaben();

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isTrue();
        assertThat(result.statusMessage()).contains("Bereit zum Veröffentlichen");
    }

    @Test
    void akzeptiertAuchGueltigeIsbn10MitX() {
        mockGueltigeEingaben();
        when(angabenCard.getIsbn()).thenReturn("3-551-55167-X");

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isTrue();
    }

    @Test
    void nenntKonkretesFeldWennGenauEinFeldFehlt() {
        mockGueltigeEingaben();
        when(hochladenCard.hasFile()).thenReturn(false);

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch die Buchdatei");
    }

    @Test
    void zaehltOffeneFelderWennMehrereFehlen() {
        mockGueltigeEingaben();
        when(angabenCard.getTitel()).thenReturn("   ");
        when(angabenCard.getSeiten()).thenReturn(0);

        var result = validator.validate(angabenCard, hochladenCard, false);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("3 offen");
    }

    @Test
    void lehntUngueltigeIsbnAb() {
        mockGueltigeEingaben();
        when(angabenCard.getIsbn()).thenReturn("12345");

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("eine gültige ISBN");
    }

    @Test
    void erkenntFehlendenAutorAlsEinzelnesFehlendesFeld() {
        mockGueltigeEingaben();
        when(angabenCard.getAutor()).thenReturn("");

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch Autor/in");
    }

    @Test
    void erkenntFehlendesGenreAlsEinzelnesFehlendesFeld() {
        mockGueltigeEingaben();
        when(angabenCard.getGenre()).thenReturn(null);

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch das Genre");
    }

    @Test
    void erkenntFehlendenKlappentextAlsEinzelnesFehlendesFeld() {
        mockGueltigeEingaben();
        when(angabenCard.getKlappentext()).thenReturn("   ");

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch der Klappentext");
    }

    @Test
    void erkenntFehlendeSpracheAlsEinzelnesFehlendesFeld() {
        mockGueltigeEingaben();
        when(angabenCard.getSprache()).thenReturn("");

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch die Sprache");
    }

    @Test
    void erkenntNullSeitenzahlAlsUngueltig() {
        mockGueltigeEingaben();
        when(angabenCard.getSeiten()).thenReturn(null);

        var result = validator.validate(angabenCard, hochladenCard, true);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch die Seitenzahl");
    }

    @Test
    void erkenntFehlendeRechtebestaetigung() {
        mockGueltigeEingaben();

        var result = validator.validate(angabenCard, hochladenCard, false);

        assertThat(result.valid()).isFalse();
        assertThat(result.statusMessage()).contains("fehlt noch die Rechtebestätigung");
    }
}