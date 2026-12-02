package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class NachrichtService {

    private final NachrichtRepository nachrichtRepository;
    private final FreundschaftService freundschaftService;

    public NachrichtService(
            NachrichtRepository nachrichtRepository,
            FreundschaftService freundschaftService
    ) {
        this.nachrichtRepository = nachrichtRepository;
        this.freundschaftService = freundschaftService;
    }

    @Transactional
    public Nachricht sende(User absender, User empfaenger, String inhalt) {
        if (absender == null || empfaenger == null) {
            throw new IllegalArgumentException("Absender und Empfänger müssen angegeben sein.");
        }

        if (absender.equals(empfaenger)) {
            throw new IllegalArgumentException("Du kannst dir selbst keine Nachricht senden.");
        }

        if (inhalt == null || inhalt.isBlank()) {
            throw new IllegalArgumentException("Die Nachricht darf nicht leer sein.");
        }

        boolean sindFreunde = freundschaftService.findeFreunde(absender).stream()
                .anyMatch(f -> (f.getNutzer1().equals(absender) && f.getNutzer2().equals(empfaenger))
                        || (f.getNutzer1().equals(empfaenger) && f.getNutzer2().equals(absender)));

        if (!sindFreunde) {
            throw new IllegalStateException("Nachrichten können nur an Freunde gesendet werden.");
        }

        return nachrichtRepository.save(
                new Nachricht(absender, empfaenger, inhalt.trim())
        );
    }

    @Transactional(readOnly = true)
    public List<Nachricht> findeUnterhaltung(User user1, User user2) {
        return nachrichtRepository
                .findByAbsenderAndEmpfaengerOrAbsenderAndEmpfaengerOrderByGesendetAmAsc(
                        user1, user2, user2, user1
                );
    }
}