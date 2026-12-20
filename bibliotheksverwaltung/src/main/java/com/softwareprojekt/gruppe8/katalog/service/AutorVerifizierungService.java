package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Service zur Verwaltung des Autoren Verifizierungsprozesses (Antragstellung,
 * Übersicht offener Anträge sowie Admin Freigabe bzw. Ablehnung)
 *
 * @author Marco Mijatovic
 */

@Service
public class AutorVerifizierungService {

    private final UserRepository userRepository;
    private final AutorRepository autorRepository;
    private final RolleRepository rolleRepository;
    private final AuthenticatedUser authenticatedUser;

    public AutorVerifizierungService(UserRepository userRepository,
                                     AutorRepository autorRepository,
                                     RolleRepository rolleRepository,
                                     AuthenticatedUser authenticatedUser) {
        this.userRepository = userRepository;
        this.autorRepository = autorRepository;
        this.rolleRepository = rolleRepository;
        this.authenticatedUser = authenticatedUser;
    }

    /**
     * Lädt den aktuell angemeldeten Nutzer frisch aus der Datenbank (inkl. verknüpftem Profil).
     *
     * @return ein Optional Objekt mit dem aktuellen User oder leer, falls nicht angemeldet
     */
    @Transactional(readOnly = true)
    public Optional<User> getCurrentUser() {
        return authenticatedUser.get().flatMap(u -> userRepository.findById(u.getId()));
    }

    /**
     * Reicht einen Verifizierungsantrag für den aktuell angemeldeten Nutzer ein und setzt dessen Status auf PENDING
     *
     * @param kuenstlerName gewünschter Autorenname oder Pseudonym
     * @param begruendung   optionale Begründung für die Prüfung durch Administratoren
     * @throws AccessDeniedException    falls kein Nutzer angemeldet ist
     * @throws IllegalStateException    falls der Nutzer bereits verifiziert ist oder ein Antrag offen ist
     * @throws IllegalArgumentException falls kuenstlerName leer ist
     */
    @Transactional
    public void antragStellen(String kuenstlerName, String begruendung) {
        User current = getCurrentUser()
                .orElseThrow(() -> new AccessDeniedException("Bitte melde dich zuerst an."));

        if (!profilIstVollstaendig(current)) {
            throw new IllegalStateException(
                    "Bitte speichere zuerst dein Profil mit Vorname, Nachname und Anzeigename."
            );
        }

        if (current.getAutorVerifizierungStatus() == AutorVerifizierungStatus.VERIFIED) {
            throw new IllegalStateException("Du bist bereits als Autor/in verifiziert.");
        }
        if (current.getAutorVerifizierungStatus() == AutorVerifizierungStatus.PENDING) {
            throw new IllegalStateException("Dein Antrag wird bereits geprüft.");
        }
        if (kuenstlerName == null || kuenstlerName.isBlank()) {
            throw new IllegalArgumentException("Bitte gib deinen Autorennamen oder dein Pseudonym an.");
        }

        current.setAutorAntragName(kuenstlerName.trim());
        current.setAutorAntragBegruendung(begruendung != null ? begruendung.trim() : "");
        current.setAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
        userRepository.save(current);
    }

    /**
     * Liefert alle Nutzerkonten, deren Autoren-Verifizierung aktuell zur Prüfung ausstehen
     *
     * @return Liste der Nutzer mit Status PENDING
     */
    @Transactional(readOnly = true)
    public List<User> findOffeneAntraege() {
        return userRepository.findByAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
    }

    /**
     * Gibt einen Verifizierungsantrag frei, verknüpft den Nutzer mit einem bestehenden
     * oder neu angelegten Autor Eintrag und vergibt die Rolle AUTHOR
     * (sofern der Nutzer nicht bereits ADMIN ist).
     *
     * @throws IllegalArgumentException falls kein Nutzer mit der angegebenen ID existiert
     */
    @Transactional
    public void antragFreigeben(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Nutzer nicht gefunden."));

        // Antragsnamen bevorzugen, sonst auf den Anzeigenamen des Profils zurückfallen
        String autorName = (user.getAutorAntragName() != null && !user.getAutorAntragName().isBlank())
                ? user.getAutorAntragName().trim()
                : user.getProfil() != null && user.getProfil().getAnzeigename() != null
                ? user.getProfil().getAnzeigename()
                : "";

        // Prüfen, ob ein Autor mit diesem Namen schon existiert, sonst neu anlegen
        Autor autor = autorRepository.findAll().stream()
                .filter(a -> a.getName() != null && a.getName().equalsIgnoreCase(autorName))
                .findFirst()
                .orElseGet(() -> {
                    Autor neu = new Autor();
                    neu.setName(autorName);
                    return autorRepository.save(neu);
                });

        user.setAutor(autor);
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        if (user.getRolle() == null || user.getRolle().getName() != RoleType.ADMIN) {
            rolleRepository.findByName(RoleType.AUTHOR)
                    .ifPresent(user::setRolle);
        }
        userRepository.save(user);
    }

    /**
     * Lehnt einen offenen Verifizierungsantrag ab und setzt den Status auf REJECTED
     *
     * @throws IllegalArgumentException falls kein Nutzer mit der angegebenen ID existiert
     */
    @Transactional
    public void antragAblehnen(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Nutzer nicht gefunden."));

        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.REJECTED);
        userRepository.save(user);
    }

    //Prüft vollständigkeit des Profils
    private boolean profilIstVollstaendig(User user) {
        if (user.getProfil() == null) {
            return false;
        }

        var profil = user.getProfil();
        return istGefuellt(profil.getVorname())
                && istGefuellt(profil.getNachname())
                && istGefuellt(profil.getAnzeigename());
    }

    private boolean istGefuellt(String wert) {
        return wert != null && !wert.isBlank();
    }
}