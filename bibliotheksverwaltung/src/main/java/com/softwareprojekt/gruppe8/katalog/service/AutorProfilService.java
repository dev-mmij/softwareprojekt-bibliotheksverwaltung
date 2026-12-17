package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Service zur Berechtigungsprüfung und Bearbeitung von verifizierten Autorenprofilen.
 *
 * @author Marco Mijatovic
 */

@Service
public class AutorProfilService {

    private final AutorRepository autorRepository;
    private final UserRepository userRepository;
    private final AuthenticatedUser authenticatedUser; // deinen bestehenden Import nutzen

    public AutorProfilService(AutorRepository autorRepository,
                            UserRepository userRepository,
                            AuthenticatedUser authenticatedUser) {
        this.autorRepository = autorRepository;
        this.userRepository = userRepository;
        this.authenticatedUser = authenticatedUser;
    }

    /**
     * Prüft, ob der aktuell angemeldete Nutzer als verifizierter Inhaber
     * der angegebenen Autorenseite berechtigt ist.
     *
     * @return true, wenn der Nutzer eingeloggt, verifiziert ({@link AutorVerifizierungStatus#VERIFIED})
     *         und mit genau diesem Autor verknüpft ist; sonst false
     */
    @Transactional(readOnly = true)
    public boolean istEigeneAutorSeite(Long autorId) {
        if (autorId == null) {
            return false;
        }
        return getCurrentUserWithAutor()
                .map(user -> user.getAutorVerifizierungStatus() == AutorVerifizierungStatus.VERIFIED
                        && user.getAutor() != null
                        && autorId.equals(user.getAutor().getId()))
                .orElse(false);
    }

    /**
     * Aktualisiert Name, Biografie und Website eines Autorenprofils nach erfolgreicher
     * Besitz- und Eingabeprüfung.
     *
     * @param autorId   ID des Autors
     * @param name      neuer Autorname
     * @param biografie neuer Biografietext
     * @param website   neue Website-URL 
     * @return das aktualisierte und gespeicherte Autor Objekt
     * @throws AccessDeniedException    falls der aktuelle Nutzer nicht Inhaber der Autorenseite ist
     * @throws IllegalArgumentException falls 'name' leer ist oder kein Autor zur ID existiert
     */
    @Transactional
    public Autor aktualisiereAutorProfil(Long autorId, String name, String biografie, String website) {
        if (!istEigeneAutorSeite(autorId)) {
            throw new AccessDeniedException("Du bist nicht berechtigt, diese Autorenseite zu bearbeiten.");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Der Autorenname darf nicht leer sein.");
        }

        Autor autor = autorRepository.findById(autorId)
                .orElseThrow(() -> new IllegalArgumentException("Autor nicht gefunden."));

        autor.setName(name.trim());
        autor.setBiografie(biografie != null ? biografie.trim() : null);
        autor.setWebsite(normalisiereWebsite(website));

        return autorRepository.save(autor);
    }

    private Optional<User> getCurrentUserWithAutor() {
        return authenticatedUser.get().flatMap(u -> userRepository.findById(u.getId()));
    }

    /**
     * Bereinigt eine eingegebene Website-URL und ergänzt (falls nicht vorhanden) fehlendes https://
     * 
     * @return die bereinigte URL oder null, falls die Eingabe null oder leer war
     */
    private String normalisiereWebsite(String website) {
        if (website == null || website.isBlank()) {
            return null;
        }
        String trimmed = website.trim();
        if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
            return "https://" + trimmed;
        }
        return trimmed;
    }
}