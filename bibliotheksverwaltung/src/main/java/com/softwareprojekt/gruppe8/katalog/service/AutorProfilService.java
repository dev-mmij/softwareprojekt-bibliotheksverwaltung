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