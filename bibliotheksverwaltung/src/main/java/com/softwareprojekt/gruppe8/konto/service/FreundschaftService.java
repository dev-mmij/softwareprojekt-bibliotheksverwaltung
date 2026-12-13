package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.entity.records.AnfrageAnzeige;
import com.softwareprojekt.gruppe8.konto.entity.records.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Freundschaften und Freundschaftsanfragen.
 *
 * <p>Die Klasse ist als Ganzes schreibgeschuetzt transaktional; nur die
 * Methoden, die tatsaechlich schreiben, tragen ein eigenes
 * {@code @Transactional} und heben die Read-Only-Optimierung auf.</p>
 *
 * <p>Keine Methode gibt Entities mit unaufgeloesten Proxies an die View.
 * Anfragen und Freunde werden zu {@link AnfrageAnzeige} bzw.
 * {@link FreundAnzeige} verdichtet, solange die Session offen ist.</p>
 */
@Service
@Transactional(readOnly = true)
public class FreundschaftService {

    private final FreundschaftRepository freundschaftRepository;
    private final FreundschaftsanfrageRepository anfrageRepository;
    private final UserRepository userRepository;
    private final NachrichtService nachrichtService;
    private final StummschaltungService stummschaltungService;

    public FreundschaftService(
            FreundschaftRepository freundschaftRepository,
            FreundschaftsanfrageRepository anfrageRepository,
            UserRepository userRepository,
            NachrichtService nachrichtService,
            StummschaltungService stummschaltungService
    ) {
        this.freundschaftRepository = freundschaftRepository;
        this.anfrageRepository = anfrageRepository;
        this.userRepository = userRepository;
        this.nachrichtService = nachrichtService;
        this.stummschaltungService = stummschaltungService;
    }

    @Transactional
    public Freundschaftsanfrage sendeAnfrage(User absender, User empfaenger) {
        if (absender == null || empfaenger == null) {
            throw new IllegalArgumentException(
                    "Absender und Empf\u00e4nger m\u00fcssen angegeben sein."
            );
        }

        if (gleicherBenutzer(absender, empfaenger)) {
            throw new IllegalArgumentException(
                    "Du kannst dir selbst keine Anfrage senden."
            );
        }

        boolean bereitsFreunde =
                freundschaftRepository.existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
                        absender, empfaenger, empfaenger, absender
                );

        if (bereitsFreunde) {
            throw new IllegalStateException(
                    "Diese Nutzer sind bereits befreundet."
            );
        }

        boolean anfrageVorhanden =
                anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                        absender, empfaenger, Anfragestatus.AUSSTEHEND
                )
                        || anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                        empfaenger, absender, Anfragestatus.AUSSTEHEND
                );

        if (anfrageVorhanden) {
            throw new IllegalStateException(
                    "Zwischen diesen Nutzern besteht bereits eine offene Anfrage."
            );
        }

        Freundschaftsanfrage anfrage = new Freundschaftsanfrage();
        anfrage.setAbsender(absender);
        anfrage.setEmpfaenger(empfaenger);
        anfrage.setStatus(Anfragestatus.AUSSTEHEND);
        anfrage.setAnfragedatum(LocalDateTime.now());

        return anfrageRepository.save(anfrage);
    }

    /**
     * Liefert die Anfragen als fertige Anzeigeobjekte. Die Gegenpartei und
     * ihr Profil werden per Join Fetch mitgeladen, der Zugriff auf den
     * Anzeigenamen findet also noch innerhalb der Transaktion statt.
     *
     * @param user     der angemeldete Nutzer
     * @param ausgehend {@code true} fuer selbst gesendete Anfragen
     * @return ein Eintrag je offener Anfrage
     */
    public List<AnfrageAnzeige> findeAnfragenFuerAnzeige(
            User user,
            boolean ausgehend
    ) {
        if (user == null) {
            return List.of();
        }

        List<Freundschaftsanfrage> anfragen = ausgehend
                ? anfrageRepository.findeAusgehendeMitProfil(
                user, Anfragestatus.AUSSTEHEND
        )
                : anfrageRepository.findeEingehendeMitProfil(
                user, Anfragestatus.AUSSTEHEND
        );

        return anfragen.stream()
                .map(anfrage -> AnfrageAnzeige.aus(
                        anfrage.getId(),
                        anzeigename(
                                ausgehend
                                        ? anfrage.getEmpfaenger()
                                        : anfrage.getAbsender()
                        ),
                        ausgehend
                ))
                .toList();
    }

    /**
     * Zaehlt die offenen Anfragen in einer Richtung, ohne die Anfrage-Objekte
     * zu laden. Fuer die Beschriftung des Umschalters reicht die Anzahl.
     */
    public long zaehleOffeneAnfragen(User user, boolean ausgehend) {
        if (user == null) {
            return 0L;
        }

        return ausgehend
                ? anfrageRepository.countByAbsenderAndStatus(
                user, Anfragestatus.AUSSTEHEND
        )
                : anfrageRepository.countByEmpfaengerAndStatus(
                user, Anfragestatus.AUSSTEHEND
        );
    }

    public List<Freundschaft> findeFreunde(User user) {
        return freundschaftRepository.findByNutzer1OrNutzer2(user, user);
    }

    /**
     * Baut die Anzeigeliste der Freunde.
     *
     * <p>Ungelesen-Zaehler und Stummschaltungen werden fuer alle Freunde in
     * je einer Abfrage geholt; die Zaehler sind mit Null vorbelegt, damit
     * Freunde ohne ungelesene Nachrichten nicht in der Ergebnismenge fehlen.</p>
     */
    public List<FreundAnzeige> findeFreundeFuerAnzeige(User user) {
        if (user == null) {
            return List.of();
        }

        List<Freundschaft> freundschaften =
                freundschaftRepository.findeMitProfil(user);

        if (freundschaften.isEmpty()) {
            return List.of();
        }

        List<Long> freundIds = freundschaften.stream()
                .map(freundschaft -> freundId(freundschaft, user))
                .toList();

        Map<Long, Long> ungelesenProFreund =
                nachrichtService.zaehleUngeleseneProAbsender(
                        user.getId(), freundIds
                );

        Set<Long> stummgeschaltet =
                stummschaltungService.stummgeschalteteIds(
                        user.getId(), freundIds
                );

        return freundschaften.stream()
                .map(freundschaft -> {
                    User freund = freundGegenueber(freundschaft, user);
                    Long freundId = freund.getId();

                    return new FreundAnzeige(
                            freundId,
                            anzeigename(freund),
                            profilbild(freund),
                            freundschaft.getSeit(),
                            ungelesenProFreund.getOrDefault(freundId, 0L),
                            stummgeschaltet.contains(freundId)
                    );
                })
                .toList();
    }

    @Transactional
    public Freundschaft akzeptiereAnfrage(
            Long anfrageId,
            User angemeldeterUser
    ) {
        Freundschaftsanfrage anfrage = anfrageRepository.findById(anfrageId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!gleicherBenutzer(anfrage.getEmpfaenger(), angemeldeterUser)) {
            throw new IllegalStateException(
                    "Du darfst diese Anfrage nicht annehmen."
            );
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException(
                    "Diese Anfrage ist nicht mehr offen."
            );
        }

        anfrage.setStatus(Anfragestatus.ANGENOMMEN);
        anfrageRepository.save(anfrage);

        Freundschaft freundschaft = new Freundschaft();
        freundschaft.setNutzer1(anfrage.getAbsender());
        freundschaft.setNutzer2(anfrage.getEmpfaenger());
        freundschaft.setSeit(LocalDateTime.now());

        return freundschaftRepository.save(freundschaft);
    }

    @Transactional
    public void lehneAnfrageAb(Long anfrageId, User angemeldeterUser) {
        Freundschaftsanfrage anfrage = anfrageRepository.findById(anfrageId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!gleicherBenutzer(anfrage.getEmpfaenger(), angemeldeterUser)) {
            throw new IllegalStateException(
                    "Du darfst diese Anfrage nicht ablehnen."
            );
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException(
                    "Diese Anfrage ist nicht mehr offen."
            );
        }

        anfrage.setStatus(Anfragestatus.ABGELEHNT);
        anfrageRepository.save(anfrage);
    }

    /**
     * Zieht eine selbst gesendete, noch offene Anfrage zurueck.
     */
    @Transactional
    public void zieheAnfrageZurueck(Long anfrageId, User angemeldeterUser) {
        Freundschaftsanfrage anfrage = anfrageRepository.findById(anfrageId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!gleicherBenutzer(anfrage.getAbsender(), angemeldeterUser)) {
            throw new IllegalStateException(
                    "Du darfst diese Anfrage nicht zur\u00fcckziehen."
            );
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException(
                    "Diese Anfrage ist nicht mehr offen."
            );
        }

        anfrageRepository.delete(anfrage);
    }

    @Transactional
    public void entferneFreund(Long eigenerUserId, Long freundId) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        if (eigenerUserId.equals(freundId)) {
            throw new IllegalArgumentException(
                    "Du kannst dich nicht selbst als Freund entfernen."
            );
        }

        int geloeschteFreundschaften =
                freundschaftRepository.loescheFreundschaft(
                        eigenerUserId,
                        freundId
                );

        if (geloeschteFreundschaften == 0) {
            throw new IllegalStateException(
                    "Diese Freundschaft wurde nicht gefunden."
            );
        }
    }

    private boolean gleicherBenutzer(User user1, User user2) {
        return user1 != null
                && user2 != null
                && user1.getId() != null
                && user1.getId().equals(user2.getId());
    }

    private User freundGegenueber(Freundschaft freundschaft, User user) {
        return gleicherBenutzer(freundschaft.getNutzer1(), user)
                ? freundschaft.getNutzer2()
                : freundschaft.getNutzer1();
    }

    private Long freundId(Freundschaft freundschaft, User user) {
        return freundGegenueber(freundschaft, user).getId();
    }

    private String anzeigename(User user) {
        if (user == null || user.getProfil() == null) {
            return null;
        }
        return user.getProfil().getAnzeigename();
    }

    private byte[] profilbild(User user) {
        if (user == null || user.getProfil() == null) {
            return null;
        }
        return user.getProfil().getProfilbild();
    }
}
