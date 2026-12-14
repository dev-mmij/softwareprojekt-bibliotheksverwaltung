package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrierungService {

    /** Mindestlaenge eines Passworts, wie beim Zuruecksetzen. */
    public static final int MIN_PASSWORT_LAENGE = 8;

    private final UserRepository userRepository;
    private final RolleRepository rolleRepository;
    private final PasswordEncoder passwordEncoder;

    public RegistrierungService(
            UserRepository userRepository,
            RolleRepository rolleRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.rolleRepository = rolleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void registrieren(
            String email,
            String passwort,
            String passwortWiederholung
    ) {
        if (passwort == null || !passwort.equals(passwortWiederholung)) {
            throw new IllegalArgumentException(
                    "Die Passwörter stimmen nicht überein.");
        }

        String bereinigteEmail = email == null ? "" : email.trim().toLowerCase();

        if (bereinigteEmail.isBlank()) {
            throw new IllegalArgumentException("Bitte gib eine E-Mail-Adresse ein.");
        }

        if (passwort.length() < MIN_PASSWORT_LAENGE) {
            throw new IllegalArgumentException(
                    "Das Passwort muss mindestens " + MIN_PASSWORT_LAENGE
                            + " Zeichen haben.");
        }

        if (userRepository.existsByEmail(bereinigteEmail)) {
            throw new IllegalArgumentException(
                    "Für diese E-Mail-Adresse existiert bereits ein Konto."
            );
        }

        Rolle userRolle = rolleRepository.findByName(RoleType.USER)
                .orElseThrow(() -> new IllegalStateException(
                        "Die Standardrolle USER ist nicht in der Datenbank vorhanden."
                ));

        User user = new User();
        user.setEmail(bereinigteEmail);
        user.setHashedPassword(passwordEncoder.encode(passwort));
        user.setRolle(userRolle);

        userRepository.save(user);
    }
}
