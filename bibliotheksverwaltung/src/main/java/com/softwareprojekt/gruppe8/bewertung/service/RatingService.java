package com.softwareprojekt.gruppe8.bewertung.service;

import java.util.Optional;
import java.util.List;
import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verwaltet die Sternebewertungen von Büchern: Angemeldete Nutzer können ihre Bewertung
 * speichern, abrufen und löschen. Außerdem liefert sie Durchschnitt und Anzahl der
 * Bewertungen für einzelne Bücher oder den Katalog.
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
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }

        // Buch laden und bis zum Ende der Transaktion fuer Schreibzugriffe sperren.
        Buch buch = entityManager.find(Buch.class, buchId, LockModeType.PESSIMISTIC_WRITE);
        if (buch == null) {
            throw new IllegalArgumentException("Buch nicht gefunden.");
        }

        Optional<Rating> existingRating =
                ratingRepository.findRating(currentUser.getId(), buch.getId());

        Rating rating;
        if (existingRating.isPresent()) {
            rating = existingRating.get();
        } else {
            rating = new Rating();
            rating.setUser(currentUser);
            rating.setBuch(buch);
        }

        rating.setStars(stars);
        return ratingRepository.save(rating);
    }

    @Transactional(readOnly = true)
    public Optional<Double> getAverageRating(Long buchId) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }
        return ratingRepository.findAverageStarsByBuchId(buchId);
    }

    @Transactional(readOnly = true)
    public long getRatingCount(Long buchId) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }
        return ratingRepository.countRatingsByBuchId(buchId);
    }

    // Lädt Bewertungsanzahl und Durchschnitt für alle Bücher mit einer SQL-Abfrage.
    // Für den Katalog einmal laden und anhand der Buch-ID zuordnen,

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
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }

        return ratingRepository.findRating(currentUser.getId(), buchId)
                .map(Rating::getStars);
    }

    @Transactional
    public void deleteOwnRating(Long buchId) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt.");
        }

        Buch buch = entityManager.find(Buch.class, buchId, LockModeType.PESSIMISTIC_WRITE);
        if (buch == null) {
            return;
        }
        ratingRepository.findRating(currentUser.getId(), buchId)
                .ifPresent(ratingRepository::delete);
    }
}