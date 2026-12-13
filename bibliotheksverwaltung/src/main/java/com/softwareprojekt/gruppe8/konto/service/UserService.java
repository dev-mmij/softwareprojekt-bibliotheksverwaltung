package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Benutzerverwaltung.
 *
 * <p>Die rein lesenden Methoden sind als {@code readOnly} markiert, damit
 * Hibernate kein Dirty-Checking und keinen Flush vorbereiten muss.</p>
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final PasswortResetService passwortResetService;
    private final EmpfehlungRepository empfehlungRepository;
    private final AutorFollowRepository autorFollowRepository;
    private final PasswortResetCodeRepository passwortResetCodeRepository;
    private final FreundschaftRepository freundschaftRepository;
    private final FreundschaftsanfrageRepository freundschaftsanfrageRepository;
    private final AngebotRepository angebotRepository;
    private final NachrichtRepository nachrichtRepository;

    public UserService(
            UserRepository repository,
            PasswortResetService passwortResetService,
            EmpfehlungRepository empfehlungRepository,
            AutorFollowRepository autorFollowRepository,
            PasswortResetCodeRepository passwortResetCodeRepository,
            FreundschaftRepository freundschaftRepository,
            FreundschaftsanfrageRepository freundschaftsanfrageRepository,
            AngebotRepository angebotRepository,
            NachrichtRepository nachrichtRepository
    ) {
        this.repository = repository;
        this.passwortResetService = passwortResetService;
        this.empfehlungRepository = empfehlungRepository;
        this.autorFollowRepository = autorFollowRepository;
        this.passwortResetCodeRepository = passwortResetCodeRepository;
        this.freundschaftRepository = freundschaftRepository;
        this.freundschaftsanfrageRepository = freundschaftsanfrageRepository;
        this.angebotRepository = angebotRepository;
        this.nachrichtRepository = nachrichtRepository;
    }

    public Optional<User> get(Long id) {
        return repository.findById(id);
    }

    public Optional<User> findeMitProfilNachEmail(String email) {
        return findeNachEmail(email);
    }

    /**
     * Laedt den Nutzer anhand der E-Mail. {@code findByEmailIgnoreCase} legt
     * in der Regel einen vollstaendigen Nutzer samt Profil in den
     * Persistence Context, sodass nachfolgende Zugriffe keine weitere
     * Abfrage ausloesen.
     */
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
     * Einstiegspunkt fuer die Loeschung. Die Transaktion umfasst das Entfernen
     * der abhaengigen Datensaetze und anschliessend des Nutzers.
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
        User user = findeNutzerOderFehler(userId);
        passwortResetService.codeAnfordern(user.getEmail());
    }

    public int count() {
        return (int) repository.count();
    }

    /**
     * Sperrt den Nutzer dauerhaft fuer die Anmeldung. Die Sperre bleibt
     * bestehen, bis sie ueber {@link #entsperren(Long)} aufgehoben wird.
     */
    @Transactional
    public void sperren(Long userId) {
        User user = findeNutzerOderFehler(userId);
        user.setGesperrt(true);
    }

    /**
     * Hebt eine bestehende Sperre wieder auf.
     */
    @Transactional
    public void entsperren(Long userId) {
        User user = findeNutzerOderFehler(userId);
        user.setGesperrt(false);
    }

    /**
     * Loescht den Nutzer mit allen abhaengigen Datensaetzen.
     *
     * <p>Die Nachrichten des Nutzers werden ueber ein Massen-UPDATE
     * entfernt, damit keine Fremdschluessel auf einen geloeschten Nutzer
     * zeigen. Achtung: die konkreten Repository-Methoden muessen zu euren
     * Entitaeten passen.</p>
     */
    @Transactional
    public void loeschen(Long userId) {
        User user = findeNutzerOderFehler(userId);

        empfehlungRepository.deleteAllByBenutzer(user);
        autorFollowRepository.deleteAllByUser_Id(userId);
        passwortResetCodeRepository.loescheAlleVon(user);
        freundschaftRepository.loescheAlleVonNutzer(userId);
        freundschaftsanfrageRepository.loescheAlleVonNutzer(userId);
        angebotRepository.loescheAlleVonVerkaeufer(userId);
        nachrichtRepository.loescheAlleVonNutzer(userId);

        // Das Profil wird durch CascadeType.ALL und orphanRemoval mitgeloescht.
        repository.delete(user);
    }

    private User findeNutzerOderFehler(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Nutzer nicht gefunden");
        }

        return repository.findById(userId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));
    }
}
