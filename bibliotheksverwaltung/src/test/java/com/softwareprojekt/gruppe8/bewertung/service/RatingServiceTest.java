package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prüft {@link RatingService}: Bewertung speichern, aktualisieren, löschen und abrufen.
 *
 * @author Moritz Rohla
 */
@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private RatingRepository ratingRepository;
    @Mock
    private AuthenticatedUser authenticatedUser;
    @Mock
    private EntityManager entityManager;
    @Mock
    private User currentUser;

    private RatingService service;

    @BeforeEach
    void setUp() {
        service = new RatingService(ratingRepository, authenticatedUser, entityManager);
    }

    private void angemeldet() {
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
        when(currentUser.getId()).thenReturn(1L);
    }

    private Buch buchGefunden() {
        Buch buch = mock(Buch.class);
        when(entityManager.find(Buch.class, 7L, LockModeType.PESSIMISTIC_WRITE)).thenReturn(buch);
        return buch;
    }

    @Test
    void saveRating_neueBewertung_wirdMitNutzerUndBuchGespeichert() {
        angemeldet();
        Buch buch = buchGefunden();
        when(buch.getId()).thenReturn(7L);
        when(ratingRepository.findRating(1L, 7L)).thenReturn(Optional.empty());
        when(ratingRepository.save(any(Rating.class))).thenAnswer(a -> a.getArgument(0));

        Rating ergebnis = service.saveRating(7L, 4);

        assertEquals(4, ergebnis.getStars());
        assertSame(currentUser, ergebnis.getUser());
        assertSame(buch, ergebnis.getBuch());
    }

    @Test
    void saveRating_vorhandeneBewertung_wirdAktualisiertStattNeuAngelegt() {
        angemeldet();
        Buch buch = buchGefunden();
        when(buch.getId()).thenReturn(7L);
        Rating bestehend = new Rating();
        bestehend.setStars(2);
        when(ratingRepository.findRating(1L, 7L)).thenReturn(Optional.of(bestehend));
        when(ratingRepository.save(bestehend)).thenReturn(bestehend);

        Rating ergebnis = service.saveRating(7L, 5);

        assertSame(bestehend, ergebnis);
        assertEquals(5, ergebnis.getStars());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 6})
    void saveRating_ungueltigeSterne_wirftExceptionUndSpeichertNichts(int stars) {
        angemeldet();
        Buch buch = buchGefunden();
        when(buch.getId()).thenReturn(7L);
        when(ratingRepository.findRating(1L, 7L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.saveRating(7L, stars));
        verify(ratingRepository, never()).save(any());
    }

}