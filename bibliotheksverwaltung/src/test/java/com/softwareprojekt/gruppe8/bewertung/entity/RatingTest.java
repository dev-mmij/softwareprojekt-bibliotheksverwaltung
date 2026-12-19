package com.softwareprojekt.gruppe8.bewertung.entity;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die Validierung der Sterne in Rating.
 *
 * @author Moritz Rohla
 */
class RatingTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5})
    void setStars_gueltigerWert_wirdGespeichert(int stars) {
        Rating rating = new Rating();
        rating.setStars(stars);
        assertEquals(stars, rating.getStars());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 6, 100})
    void setStars_ungueltigerWert_wirftException(int stars) {
        Rating rating = new Rating();
        assertThrows(IllegalArgumentException.class, () -> rating.setStars(stars));
    }
}