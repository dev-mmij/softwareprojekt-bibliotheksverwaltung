package com.softwareprojekt.gruppe8.konto.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;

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
     * Sucht anhand der E-Mail-Adresse. Das zugehörige Profil muss im Repository
     * mitgeladen werden, z. B. per @EntityGraph(attributePaths = "profil").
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
        repository.deleteById(id);
    }

    public Page<User> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Page<User> list(Pageable pageable, Specification<User> filter) {
        return repository.findAll(filter, pageable);
    }

    @Transactional(readOnly = true)
    public void passwortZuruecksetzen(Long userId) {
        if (!repository.existsById(userId)) {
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
        if (!repository.existsById(userId)) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        repository.deleteById(userId);
    }
}