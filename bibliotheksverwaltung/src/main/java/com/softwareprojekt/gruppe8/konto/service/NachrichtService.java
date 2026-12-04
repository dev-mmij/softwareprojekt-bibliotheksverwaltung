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
    private final BlockierungService blockierungService;

    public NachrichtService(
            NachrichtRepository nachrichtRepository,
            UserRepository userRepository,
            FreundschaftRepository freundschaftRepository,
            BlockierungService blockierungService
    ) {
        this.nachrichtRepository = nachrichtRepository;
        this.userRepository = userRepository;
        this.freundschaftRepository = freundschaftRepository;
        this.blockierungService = blockierungService;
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
            throw new IllegalArgumentException(
                    "Die Nachricht darf nicht leer sein."
            );
        }

        User absender = userRepository.findById(absenderId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Absender nicht gefunden."));
        User empfaenger = userRepository.findById(empfaengerId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Empfänger nicht gefunden."));

        if (blockierungService.blockiertEinerVonBeiden(absenderId, empfaengerId)) {
            throw new IllegalStateException(
                    "Nachrichten können zwischen diesen Nutzern nicht gesendet werden."
            );
        }

        List<Freundschaft> freundschaften =
                freundschaftRepository.findByNutzer1OrNutzer2(absender, absender);

        boolean sindFreunde = freundschaften.stream().anyMatch(freundschaft ->
                (freundschaft.getNutzer1().getId().equals(absenderId)
                        && freundschaft.getNutzer2().getId().equals(empfaengerId))
                        || (freundschaft.getNutzer2().getId().equals(absenderId)
                        && freundschaft.getNutzer1().getId().equals(empfaengerId))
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
                        eigenerUser,
                        freund,
                        freund,
                        eigenerUser
                )
                .stream()
                .map(nachricht -> new NachrichtAnzeige(
                        nachricht.getInhalt(),
                        nachricht.getAbsender().getId().equals(eigenerUserId),
                        nachricht.getGesendetAm()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public long zaehleUngeleseneNachrichten(Long eigenerUserId, Long freundId) {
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
                .countByAbsenderAndEmpfaengerAndGelesenFalse(freund, eigenerUser);
    }

    @Transactional
    public void markiereAlsGelesen(Long eigenerUserId, Long freundId) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        User eigenerUser = userRepository.findById(eigenerUserId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Benutzer nicht gefunden."));
        User freund = userRepository.findById(freundId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Freund nicht gefunden."));

        List<Nachricht> ungeleseneNachrichten = nachrichtRepository
                .findByAbsenderAndEmpfaengerAndGelesenFalse(freund, eigenerUser);

        ungeleseneNachrichten.forEach(nachricht -> nachricht.setGelesen(true));
        nachrichtRepository.saveAll(ungeleseneNachrichten);
    }
}