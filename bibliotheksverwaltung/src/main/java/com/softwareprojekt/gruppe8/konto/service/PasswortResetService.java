package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.PasswortResetCode;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.PasswortResetCodeRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class PasswortResetService {

    private static final Logger LOG = LoggerFactory.getLogger(PasswortResetService.class);
    private static final Duration GUELTIGKEIT = Duration.ofMinutes(15);
    private static final int MAX_FEHLVERSUCHE = 5;
    public static final int MIN_PASSWORT_LAENGE = 8;

    private final UserRepository userRepository;
    private final PasswortResetCodeRepository codeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final SecureRandom random = new SecureRandom();
    private final String absender;

    public PasswortResetService(
            UserRepository userRepository,
            PasswortResetCodeRepository codeRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender,
            @Value("${readly.mail.absender}") String absender
    ) {
        this.userRepository = userRepository;
        this.codeRepository = codeRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
        this.absender = absender;
    }

    /**
     * Erzeugt einen Code und verschickt ihn. Gibt bewusst nichts zurück,
     * damit nicht verraten wird, ob die E-Mail existiert.
     */
    @Transactional
    public void codeAnfordern(String email) {
        Optional<User> userOpt = findeUser(email);
        if (userOpt.isEmpty()) {
            return;
        }
        User user = userOpt.get();

        codeRepository.loescheAlleVon(user);

        String code = String.format("%06d", random.nextInt(1_000_000));

        PasswortResetCode resetCode = new PasswortResetCode();
        resetCode.setUser(user);
        resetCode.setCodeHash(passwordEncoder.encode(code));
        resetCode.setAblaufZeit(Instant.now().plus(GUELTIGKEIT));
        codeRepository.save(resetCode);

        sendeMail(user.getEmail(), code);
    }

    /** Prüft den Code; Fehlversuche werden gezählt. */
    @Transactional
    public boolean codePruefen(String email, String code) {
        return findeGueltigenCode(email)
                .map(resetCode -> vergleiche(resetCode, code))
                .orElse(false);
    }

    /** Prüft den Code erneut und setzt das neue Passwort. */
    @Transactional
    public void passwortSetzen(String email, String code, String neuesPasswort) {
        if (neuesPasswort == null || neuesPasswort.length() < MIN_PASSWORT_LAENGE) {
            throw new IllegalArgumentException(
                    "Das Passwort muss mindestens " + MIN_PASSWORT_LAENGE + " Zeichen haben.");
        }

        PasswortResetCode resetCode = findeGueltigenCode(email)
                .filter(c -> vergleiche(c, code))
                .orElseThrow(() -> new IllegalStateException(
                        "Der Code ist ungültig oder abgelaufen."));

        User user = resetCode.getUser();
        user.setHashedPassword(passwordEncoder.encode(neuesPasswort));
        resetCode.setVerwendet(true);
    }

    private boolean vergleiche(PasswortResetCode resetCode, String code) {
        if (code != null && passwordEncoder.matches(code.trim(), resetCode.getCodeHash())) {
            return true;
        }
        resetCode.erhoeheFehlversuche();
        return false;
    }

    private Optional<PasswortResetCode> findeGueltigenCode(String email) {
        return findeUser(email)
                .flatMap(codeRepository::findFirstByUserAndVerwendetFalseOrderByIdDesc)
                .filter(c -> !c.istAbgelaufen())
                .filter(c -> c.getFehlversuche() < MAX_FEHLVERSUCHE);
    }

    private Optional<User> findeUser(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByEmailIgnoreCase(email.trim());
    }

    private void sendeMail(String empfaenger, String code) {
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(absender);
        mail.setTo(empfaenger);
        mail.setSubject("Dein Readly-Code zum Zurücksetzen des Passworts");
        mail.setText("""
                Hallo,

                dein Code zum Zurücksetzen deines Passworts lautet:

                %s

                Der Code ist 15 Minuten gültig. Falls du das nicht angefordert hast,
                kannst du diese E-Mail ignorieren.

                Dein Readly-Team
                """.formatted(code));
        try {
            mailSender.send(mail);
        } catch (MailException e) {
            LOG.error("Reset-Mail konnte nicht gesendet werden", e);
            throw new IllegalStateException("Die E-Mail konnte nicht gesendet werden.");
        }
    }
}
