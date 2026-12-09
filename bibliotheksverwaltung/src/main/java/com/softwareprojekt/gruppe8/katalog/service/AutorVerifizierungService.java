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

    @Transactional(readOnly = true)
    public Optional<User> getCurrentUser() {
        return authenticatedUser.get().flatMap(u -> userRepository.findById(u.getId()));
    }

    @Transactional
    public void antragStellen(String kuenstlerName, String begruendung) {
        User current = getCurrentUser()
                .orElseThrow(() -> new AccessDeniedException("Bitte melde dich zuerst an."));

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

    @Transactional(readOnly = true)
    public List<User> findOffeneAntraege() {
        return userRepository.findByAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
    }

    @Transactional
    public void antragFreigeben(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Nutzer nicht gefunden."));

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

    @Transactional
    public void antragAblehnen(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Nutzer nicht gefunden."));

        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.REJECTED);
        userRepository.save(user);
    }
}