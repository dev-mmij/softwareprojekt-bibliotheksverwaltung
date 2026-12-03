package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NachrichtService {

    private final NachrichtRepository nachrichtRepository;
    private final UserRepository userRepository;
    private final FreundschaftRepository freundschaftRepository;

    public NachrichtService(
            NachrichtRepository nachrichtRepository,
            UserRepository userRepository,
            FreundschaftRepository freundschaftRepository
    ) {
        this.nachrichtRepository = nachrichtRepository;
        this.userRepository = userRepository;
        this.freundschaftRepository = freundschaftRepository;
    }

    @Transactional
    public Nachricht sende(Long absenderId, Long empfaengerId, String inhalt) {
        if (absenderId == null || empfaengerId == null) {
            throw new IllegalArgumentException("Absender und Empfänger fehlen.");
        }
        if (absenderId.equals(empfaengerId)) {
            throw new IllegalArgumentException(
                    "Du kannst dir selbst keine Nachricht senden."
            );
        }
        if (inhalt == null || inhalt.isBlank()) {
            throw new IllegalArgumentException("Die Nachricht darf nicht leer sein.");
        }

        User absender = userRepository.findById(absenderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Absender nicht gefunden."));
        User empfaenger = userRepository.findById(empfaengerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Empfänger nicht gefunden."));

        List<Freundschaft> freundschaften =
                freundschaftRepository.findByNutzer1OrNutzer2(absender, absender);

        boolean sindFreunde = freundschaften.stream().anyMatch(f ->
                (f.getNutzer1().getId().equals(absenderId)
                        && f.getNutzer2().getId().equals(empfaengerId))
                        || (f.getNutzer2().getId().equals(absenderId)
                        && f.getNutzer1().getId().equals(empfaengerId))
        );

        if (!sindFreunde) {
            throw new IllegalStateException(
                    "Nachrichten können nur an Freunde gesendet werden."
            );
        }

        return nachrichtRepository.save(
                new Nachricht(absender, empfaenger, inhalt.trim())
        );
    }

    @Transactional(readOnly = true)
    public List<NachrichtAnzeige> findeUnterhaltung(
            Long eigenerUserId,
            Long freundId
    ) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        User eigenerUser = userRepository.findById(eigenerUserId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Benutzer nicht gefunden."));
        User freund = userRepository.findById(freundId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Freund nicht gefunden."));

        return nachrichtRepository
                .findByAbsenderAndEmpfaengerOrAbsenderAndEmpfaengerOrderByGesendetAmAsc(
                        eigenerUser, freund, freund, eigenerUser
                )
                .stream()
                .map(nachricht -> new NachrichtAnzeige(
                        nachricht.getInhalt(),
                        nachricht.getAbsender().getId().equals(eigenerUserId)
                ))
                .toList();
    }

    private User ermittleAnderenNutzer(Freundschaft freundschaft) {
        if (freundschaft.getNutzer1() == null
                || freundschaft.getNutzer2() == null) {
            throw new IllegalStateException(
                    "Eine Freundschaft enthält keinen vollständigen Nutzer."
            );
        }

        // Die Abfrage liefert Freundschaften, bei denen nutzer1 der Absender ist
        // oder nutzer2 der Absender ist. Hier wird jeweils der andere Nutzer gewählt.
        return freundschaft.getNutzer1();
    }
}