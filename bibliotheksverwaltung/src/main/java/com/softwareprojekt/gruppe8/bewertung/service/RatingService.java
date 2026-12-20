package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Verwaltet die Sternebewertungen der Nutzer und liefert die Bewertungsübersicht
 * für einzelne Bücher und den Katalog.
 *
 * @author Moritz Rohla
 */

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final AuthenticatedUser authenticatedUser;
    private final EntityManager entityManager;

    public RatingService(RatingRepository ratingRepository,
                         AuthenticatedUser authenticatedUser,
                         EntityManager entityManager) {
        this.ratingRepository = ratingRepository;
        this.authenticatedUser = authenticatedUser;
        this.entityManager = entityManager;
    }

    @Transactional
    public Rating saveRating(Long buchId, int stars) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);

        Buch buch = ladeBuchMitSperre(buchId);
        if (buch == null) {
            throw new IllegalArgumentException("Buch nicht gefunden.");
        }

        Rating rating = ratingRepository.findRating(currentUser.getId(), buch.getId())
                .orElseGet(() -> {
                    Rating neu = new Rating();
                    neu.setUser(currentUser);
                    neu.setBuch(buch);
                    return neu;
                });

        rating.setStars(stars);
        return ratingRepository.save(rating);
    }

    @Transactional(readOnly = true)
    public Optional<Double> getAverageRating(Long buchId) {
        pruefeBuchId(buchId);
        return ratingRepository.findAverageStarsByBuchId(buchId);
    }

    @Transactional(readOnly = true)
    public long getRatingCount(Long buchId) {
        pruefeBuchId(buchId);
        return ratingRepository.countRatingsByBuchId(buchId);
    }

    @Transactional(readOnly = true)
    public List<RatingSummaryDto> getAllRatingSummaries() {
        return ratingRepository.findAllRatingSummaries().stream()
                .map(row -> new RatingSummaryDto(
                        row.getBuchId(),
                        row.getRatingCount(),
                        row.getAverageRating()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Integer> getOwnStars(Long buchId) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);

        pruefeBuchId(buchId);

        return ratingRepository.findRating(currentUser.getId(), buchId)
                .map(Rating::getStars);
    }

    @Transactional
    public void deleteOwnRating(Long buchId) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);
        Buch buch = ladeBuchMitSperre(buchId);
        if (buch == null) {
            return;
        }
        ratingRepository.findRating(currentUser.getId(), buchId)
                .ifPresent(ratingRepository::delete);
    }

    // Speichern und Löschen sperren dasselbe Buch bis zum Ende der Transaktion.
    private Buch ladeBuchMitSperre(Long buchId) {
        pruefeBuchId(buchId);
        return entityManager.find(Buch.class, buchId, LockModeType.PESSIMISTIC_WRITE);
    }

    private static void pruefeBuchId(Long buchId) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }
    }
}