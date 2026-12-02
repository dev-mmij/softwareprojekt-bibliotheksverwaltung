package com.softwareprojekt.gruppe8.bewertung.service;

import java.util.Optional;
import com.softwareprojekt.gruppe8.bewertung.entity.Rating;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RatingService {

    private final RatingRepository ratingRepository;
    private final AuthenticatedUser authenticatedUser;

    public RatingService(RatingRepository ratingRepository,
                         AuthenticatedUser authenticatedUser) {
        this.ratingRepository = ratingRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional
    public Rating saveRating(Buch buch, int stars) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (buch == null || buch.getId() == null) {
            throw new IllegalArgumentException("Buch unbekannt.");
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
}
