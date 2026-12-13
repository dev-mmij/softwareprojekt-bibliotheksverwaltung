package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.entity.records.NachrichtAnzeige;
import com.softwareprojekt.gruppe8.konto.repository.NachrichtRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nachrichten zwischen befreundeten Nutzern.
 *
 * <p>Die Lesemethoden arbeiten mit IDs statt mit geladenen {@code User}-
 * Instanzen. Die frueheren {@code findById}-Aufrufe waren reine
 * Existenzpruefungen und kosteten pro Aufruf zwei zusaetzliche Abfragen.</p>
 */
@Service
@Transactional(readOnly = true)
public class NachrichtService {

    private final NachrichtRepository nachrichtRepository;
    private final UserRepository userRepository;
    private final BlockierungService blockierungService;
    private final FreundschaftLookup freundschaftLookup;

    public NachrichtService(
            NachrichtRepository nachrichtRepository,
            UserRepository userRepository,
            BlockierungService blockierungService,
            FreundschaftLookup freundschaftLookup
    ) {
        this.nachrichtRepository = nachrichtRepository;
        this.userRepository = userRepository;
        this.blockierungService = blockierungService;
        this.freundschaftLookup = freundschaftLookup;
    }

    @Transactional
    public Nachricht sende(Long absenderId, Long empfaengerId, String inhalt) {
        if (absenderId == null || empfaengerId == null) {
            throw new IllegalArgumentException("Absender und Empf\u00e4nger fehlen.");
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

        if (blockierungService.blockiertEinerVonBeiden(absenderId, empfaengerId)) {
            throw new IllegalStateException(
                    "Nachrichten k\u00f6nnen zwischen diesen Nutzern nicht gesendet werden."
            );
        }

        // Eine EXISTS-Abfrage statt aller Freundschaften des Absenders.
        if (!freundschaftLookup.sindBefreundet(absenderId, empfaengerId)) {
            throw new IllegalStateException(
                    "Nachrichten k\u00f6nnen nur an Freunde gesendet werden."
            );
        }

        User absender = userRepository.getReferenceById(absenderId);
        User empfaenger = userRepository.getReferenceById(empfaengerId);

        return nachrichtRepository.save(
                new Nachricht(absender, empfaenger, inhalt.trim())
        );
    }

    public List<NachrichtAnzeige> findeUnterhaltung(
            Long eigenerUserId,
            Long freundId
    ) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        return nachrichtRepository
                .findeUnterhaltung(eigenerUserId, freundId)
                .stream()
                .map(nachricht -> new NachrichtAnzeige(
                        nachricht.getInhalt(),
                        nachricht.getAbsender().getId().equals(eigenerUserId),
                        nachricht.getGesendetAm()
                ))
                .toList();
    }

    /**
     * Zaehlt die ungelesenen Nachrichten eines Absenders beim eigenen Nutzer.
     */
    public long zaehleUngeleseneNachrichten(Long eigenerUserId, Long freundId) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        return nachrichtRepository.zaehleUngelesene(eigenerUserId, freundId);
    }

    /**
     * Zaehlt die ungelesenen Nachrichten fuer mehrere Absender in einer
     * einzigen Abfrage. Absender ohne ungelesene Nachrichten fehlen in der
     * Ergebnismenge; der Aufrufer arbeitet mit {@code getOrDefault}.
     *
     * @param eigenerUserId der angemeldete Nutzer (Empfaenger)
     * @param freundIds     die Absender, deren Zaehler gebraucht werden
     * @return Zuordnung Absender-Id zu Anzahl ungelesener Nachrichten
     */
    public Map<Long, Long> zaehleUngeleseneProAbsender(
            Long eigenerUserId,
            Collection<Long> freundIds
    ) {
        if (eigenerUserId == null || freundIds == null || freundIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, Long> ergebnis = new HashMap<>();
        for (Object[] zeile : nachrichtRepository
                .zaehleUngeleseneGruppiert(eigenerUserId, freundIds)) {
            ergebnis.put((Long) zeile[0], ((Number) zeile[1]).longValue());
        }
        return ergebnis;
    }

    /**
     * Markiert alle ungelesenen Nachrichten eines Absenders als gelesen.
     * Ein einzelnes UPDATE ersetzt das Laden, Aendern und Speichern jeder
     * einzelnen Nachricht.
     *
     * @return Anzahl der geaenderten Nachrichten
     */
    @Transactional
    public int markiereAlsGelesen(Long eigenerUserId, Long freundId) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        return nachrichtRepository.markiereGelesen(eigenerUserId, freundId);
    }

    /**
     * Kennzeichnet alle Nachrichten des Nutzers als gelesen. Fuer die
     * Loeschung eines Kontos, damit keine verwaisten Zaehler entstehen.
     *
     * @param eigenerUserId der angemeldete Nutzer (Empfaenger)
     * @param freundId      der Absender
     * @return Anzahl der geaenderten Nachrichten
     */
    @Transactional
    public int markiereUnterhaltungAlsGelesen(
            Long eigenerUserId,
            Long freundId
    ) {
        return markiereAlsGelesen(eigenerUserId, freundId);
    }
}
