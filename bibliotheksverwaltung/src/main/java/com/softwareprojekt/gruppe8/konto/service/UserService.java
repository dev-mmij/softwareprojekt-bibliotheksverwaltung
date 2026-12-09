package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public Optional<User> get(Long id) {
        return repository.findById(id);
    }

    /**
     * Sucht einen Nutzer anhand seiner E-Mail-Adresse.
     */
    @Transactional(readOnly = true)
    public Optional<User> findeMitProfilNachEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        return repository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional(readOnly = true)
    public Optional<User> findeNachEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }

        return repository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional
    public User save(User entity) {
        return repository.save(entity);
    }

    public void delete(Long id) {
        loeschen(id);
    }

    public Page<User> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Page<User> list(Pageable pageable, Specification<User> filter) {
        return repository.findAll(filter, pageable);
    }

    /**
     * Löst den Passwort-Reset für einen Nutzer aus.
     *
     * Der eigentliche Reset-Ablauf ist noch nicht implementiert.
     */
    @Transactional(readOnly = true)
    public void passwortZuruecksetzen(Long userId) {
        if (userId == null || !repository.existsById(userId)) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        throw new UnsupportedOperationException(
                "Der Passwort-Reset-Ablauf ist noch nicht implementiert."
        );
    }

    public int count() {
        return (int) repository.count();
    }

    @Transactional
    public void timeout(Long userId, Instant bis) {
        User user = repository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));

        if (bis == null || !bis.isAfter(Instant.now())) {
            throw new IllegalArgumentException(
                    "Das Timeout muss in der Zukunft liegen"
            );
        }

        user.setGesperrtBis(bis);
    }

    @Transactional
    public void timeoutAufheben(Long userId) {
        User user = repository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));

        user.setGesperrtBis(null);
    }

    @Transactional
    public void loeschen(Long userId) {
        if (userId == null || !repository.existsById(userId)) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        repository.deleteById(userId);
    }
}