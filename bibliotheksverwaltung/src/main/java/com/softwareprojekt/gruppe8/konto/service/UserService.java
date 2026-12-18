package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.RegalRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.NewsEntryRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.RatingRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsfeedbackRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.BlockierungRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.StummschaltungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.AngebotRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufRepository;
import com.softwareprojekt.gruppe8.marktplatz.repository.KaufbewertungRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Benutzerverwaltung.
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository repository;
    private final PasswortResetService passwortResetService;
    private final EmpfehlungRepository empfehlungRepository;
    private final EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository;
    private final AutorFollowRepository autorFollowRepository;
    private final PasswortResetCodeRepository passwortResetCodeRepository;
    private final FreundschaftRepository freundschaftRepository;
    private final FreundschaftsanfrageRepository freundschaftsanfrageRepository;
    private final AngebotRepository angebotRepository;
    private final KaufRepository kaufRepository;
    private final KaufbewertungRepository kaufbewertungRepository;
    private final NachrichtRepository nachrichtRepository;
    private final BlockierungRepository blockierungRepository;
    private final StummschaltungRepository stummschaltungRepository;
    private final BibliothekseintragRepository bibliothekseintragRepository;
    private final RegalRepository regalRepository;
    private final WunschlisteneintragRepository wunschlisteneintragRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final CommentRepository commentRepository;
    private final RatingRepository ratingRepository;
    private final NewsEntryRepository newsEntryRepository;
    private final RolleRepository rolleRepository;

    public UserService(
            UserRepository repository,
            PasswortResetService passwortResetService,
            EmpfehlungRepository empfehlungRepository,
            EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository,
            AutorFollowRepository autorFollowRepository,
            PasswortResetCodeRepository passwortResetCodeRepository,
            FreundschaftRepository freundschaftRepository,
            FreundschaftsanfrageRepository freundschaftsanfrageRepository,
            AngebotRepository angebotRepository,
            KaufRepository kaufRepository,
            KaufbewertungRepository kaufbewertungRepository,
            NachrichtRepository nachrichtRepository,
            BlockierungRepository blockierungRepository,
            StummschaltungRepository stummschaltungRepository,
            BibliothekseintragRepository bibliothekseintragRepository,
            RegalRepository regalRepository,
            WunschlisteneintragRepository wunschlisteneintragRepository,
            CommentLikeRepository commentLikeRepository,
            CommentRepository commentRepository,
            RatingRepository ratingRepository,
            NewsEntryRepository newsEntryRepository,
            RolleRepository rolleRepository
    ) {
        this.repository = repository;
        this.passwortResetService = passwortResetService;
        this.empfehlungRepository = empfehlungRepository;
        this.empfehlungsfeedbackRepository = empfehlungsfeedbackRepository;
        this.autorFollowRepository = autorFollowRepository;
        this.passwortResetCodeRepository = passwortResetCodeRepository;
        this.freundschaftRepository = freundschaftRepository;
        this.freundschaftsanfrageRepository = freundschaftsanfrageRepository;
        this.angebotRepository = angebotRepository;
        this.kaufRepository = kaufRepository;
        this.kaufbewertungRepository = kaufbewertungRepository;
        this.nachrichtRepository = nachrichtRepository;
        this.blockierungRepository = blockierungRepository;
        this.stummschaltungRepository = stummschaltungRepository;
        this.bibliothekseintragRepository = bibliothekseintragRepository;
        this.regalRepository = regalRepository;
        this.wunschlisteneintragRepository = wunschlisteneintragRepository;
        this.commentLikeRepository = commentLikeRepository;
        this.commentRepository = commentRepository;
        this.ratingRepository = ratingRepository;
        this.newsEntryRepository = newsEntryRepository;
        this.rolleRepository = rolleRepository;
    }

    public Optional<User> get(Long id) {
        return repository.findById(id);
    }

    public Optional<User> findeMitProfilNachEmail(String email) {
        return findeNachEmail(email);
    }

    /**
     * Lädt den Nutzer anhand der E-Mail-Adresse.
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
     * Löschung durch einen Admin. Das eigene Konto kann hier nicht
     * gelöscht werden; dafür gibt es {@link #eigenesKontoLoeschen(Long)}.
     */
    @Transactional
    public void delete(Long id, Long ausfuehrenderId) {
        if (id != null && id.equals(ausfuehrenderId)) {
            throw new IllegalStateException(
                    "Du kannst dich nicht selbst löschen.");
        }
        loeschen(id);
    }

    /**
     * Löschung des eigenen Kontos aus den Kontoeinstellungen.
     * Hier ist die Selbstlöschung erlaubt, auch für Admins.
     */
    @Transactional
    public void eigenesKontoLoeschen(Long userId) {
        loeschen(userId);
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

    @Transactional
    public void sperren(Long userId, Long ausfuehrenderId) {
        if (userId != null && userId.equals(ausfuehrenderId)) {
            throw new IllegalStateException(
                    "Du kannst dich nicht selbst sperren.");
        }
        User user = findeNutzerOderFehler(userId);
        user.setGesperrt(true);
    }

    @Transactional
    public void entsperren(Long userId) {
        User user = findeNutzerOderFehler(userId);
        user.setGesperrt(false);
    }

    /**
     * Ernennt den Nutzer zum Admin. Ist er bereits Admin, passiert nichts.
     */
    @Transactional
    public void zumAdminErnennen(Long userId) {
        User user = findeNutzerOderFehler(userId);

        if (user.getRolle() != null
                && user.getRolle().getName() == RoleType.ADMIN) {
            return;
        }

        Rolle adminRolle = rolleRepository.findByName(RoleType.ADMIN)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Admin-Rolle nicht vorhanden"));

        user.setRolle(adminRolle);
    }

    /**
     * Entzieht einem Admin die Adminrechte und macht ihn zum normalen
     * Nutzer. Nicht erlaubt beim eigenen Konto; bei einem Nicht-Admin
     * passiert nichts.
     */
    @Transactional
    public void adminRechteEntziehen(Long userId, Long ausfuehrenderId) {
        if (userId != null && userId.equals(ausfuehrenderId)) {
            throw new IllegalStateException(
                    "Du kannst dir nicht selbst die Adminrechte entziehen.");
        }

        User user = findeNutzerOderFehler(userId);

        if (user.getRolle() == null
                || user.getRolle().getName() != RoleType.ADMIN) {
            return;
        }

        Rolle userRolle = rolleRepository.findByName(RoleType.USER)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "User-Rolle nicht vorhanden"));

        user.setRolle(userRolle);
    }

    /**
     * Prueft innerhalb einer Transaktion, ob der Nutzer Admin ist
     * (vermeidet LazyInitializationException in der View).
     */
    public boolean istAdmin(Long userId) {
        return repository.findById(userId)
                .map(u -> u.getRolle() != null
                        && u.getRolle().getName() == RoleType.ADMIN)
                .orElse(false);
    }

    /**
     * Löscht den Nutzer mit den hier explizit behandelten abhängigen Daten.
     */
    @Transactional
    public void loeschen(Long userId) {
        User user = findeNutzerOderFehler(userId);

        empfehlungRepository.deleteAllByBenutzer(user);
        empfehlungsfeedbackRepository.deleteAllByBenutzer(user);
        autorFollowRepository.deleteAllByUser_Id(userId);
        passwortResetCodeRepository.loescheAlleVon(user);
        freundschaftRepository.loescheAlleVonNutzer(userId);
        freundschaftsanfrageRepository.loescheAlleVonNutzer(userId);
        blockierungRepository.loescheAlleVonNutzer(userId);
        stummschaltungRepository.loescheAlleVonNutzer(userId);

        // Erst Käufe und deren Bewertungen, dann die Angebote selbst löschen
        // (FKs kauf.angebot_id und kaufbewertung.kauf_id sind NOT NULL).
        kaufbewertungRepository.loescheAlleVonNutzer(userId);
        kaufRepository.loescheAlleVonNutzer(userId);

        angebotRepository.loescheAlleVonVerkaeufer(userId);
        nachrichtRepository.loescheAlleVonNutzer(userId);

        wunschlisteneintragRepository.loescheAlleVonNutzer(userId);

        // Erst Join-Tabellen-Verknüpfungen, dann Regale und Einträge löschen.
        regalRepository.loescheRegalVerknuepfungenVonNutzer(userId);
        bibliothekseintragRepository
                .loescheRegalVerknuepfungenZuBibliothekseintraegen(userId);

        regalRepository.loescheAlleVonNutzer(userId);
        bibliothekseintragRepository.loescheAlleVonNutzer(userId);

        // Likes des Nutzers und Likes auf seinen Kommentaren zuerst löschen.
        commentLikeRepository.loescheLikesVonNutzer(userId);
        commentLikeRepository.loescheLikesAufKommentarenVonNutzer(userId);
        commentRepository.loescheAlleVonNutzer(userId);

        ratingRepository.loescheAlleVonNutzer(userId);

        // Ankündigungen des Nutzers entfernen (FK erstellt_von_id).
        newsEntryRepository.loescheAlleVonNutzer(userId);

        // Das Profil wird laut bisherigem Code durch CascadeType.ALL
        // und orphanRemoval mitgelöscht.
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
