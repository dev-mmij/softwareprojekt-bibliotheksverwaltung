package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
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
    private final PasswortResetService passwortResetService;
    private final EmpfehlungRepository empfehlungRepository;
    private final AutorFollowRepository autorFollowRepository;
    private final PasswortResetCodeRepository passwortResetCodeRepository;
    private final FreundschaftRepository freundschaftRepository;
    private final FreundschaftsanfrageRepository freundschaftsanfrageRepository;
    private final AngebotRepository angebotRepository;

    public UserService(
            UserRepository repository,
            PasswortResetService passwortResetService,
            EmpfehlungRepository empfehlungRepository,
            AutorFollowRepository autorFollowRepository,
            PasswortResetCodeRepository passwortResetCodeRepository,
            FreundschaftRepository freundschaftRepository,
            FreundschaftsanfrageRepository freundschaftsanfrageRepository,
            AngebotRepository angebotRepository
    ) {
        this.repository = repository;
        this.passwortResetService = passwortResetService;
        this.empfehlungRepository = empfehlungRepository;
        this.autorFollowRepository = autorFollowRepository;
        this.passwortResetCodeRepository = passwortResetCodeRepository;
        this.freundschaftRepository = freundschaftRepository;
        this.freundschaftsanfrageRepository = freundschaftsanfrageRepository;
        this.angebotRepository = angebotRepository;
    }

    public Optional<User> get(Long id) {
        return repository.findById(id);
    }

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

    /**
     * Einstiegspunkt für die Löschung. Die Transaktion umfasst das Entfernen
     * der abhängigen Datensätze und anschließend des Nutzers.
     */
    @Transactional
    public void delete(Long id) {
        loeschen(id);
    }

    public Page<User> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    public Page<User> list(
            Pageable pageable,
            Specification<User> filter
    ) {
        return repository.findAll(filter, pageable);
    }

    @Transactional
    public void passwortZuruecksetzen(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        User user = repository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));

        passwortResetService.codeAnfordern(user.getEmail());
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
        if (userId == null) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        User user = repository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));

        empfehlungRepository.deleteAllByBenutzer(user);
        autorFollowRepository.deleteAllByUser_Id(userId);
        passwortResetCodeRepository.loescheAlleVon(user);
        freundschaftRepository.loescheAlleVonNutzer(userId);
        freundschaftsanfrageRepository.loescheAlleVonNutzer(userId);
        angebotRepository.loescheAlleVonVerkaeufer(userId);

        // Das Profil wird durch CascadeType.ALL und orphanRemoval mitgelöscht.
        repository.delete(user);
    }
}