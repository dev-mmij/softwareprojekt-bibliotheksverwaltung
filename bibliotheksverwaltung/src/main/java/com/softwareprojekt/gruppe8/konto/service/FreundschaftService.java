package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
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

    public Freundschaftsanfrage sendeAnfrage(User absender, User empfaenger) {
        if (absender == null || empfaenger == null) {
            throw new IllegalArgumentException(
                    "Absender und Empfänger müssen angegeben sein."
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

    @Transactional(readOnly = true)
    public List<Freundschaftsanfrage> findeEingehendeAnfragen(User empfaenger) {
        return anfrageRepository.findByEmpfaengerAndStatus(
                empfaenger,
                Anfragestatus.AUSSTEHEND
        );
    }

    @Transactional(readOnly = true)
    public List<Freundschaftsanfrage> findeAusgehendeAnfragen(User absender) {
        return anfrageRepository.findByAbsenderAndStatus(
                absender,
                Anfragestatus.AUSSTEHEND
        );
    }

    @Transactional(readOnly = true)
    public List<Freundschaft> findeFreunde(User user) {
        return freundschaftRepository.findByNutzer1OrNutzer2(user, user);
    }

    @Transactional(readOnly = true)
    public List<FreundAnzeige> findeFreundeFuerAnzeige(User user) {
        return freundschaftRepository.findByNutzer1OrNutzer2(user, user)
                .stream()
                .map(freundschaft -> {
                    User freund = gleicherBenutzer(
                            freundschaft.getNutzer1(),
                            user
                    )
                            ? freundschaft.getNutzer2()
                            : freundschaft.getNutzer1();

                    String anzeigename = freund.getProfil() == null
                            ? null
                            : freund.getProfil().getAnzeigename();

                    byte[] profilbild = freund.getProfil() == null
                            ? null
                            : freund.getProfil().getProfilbild();

                    long ungeleseneNachrichten =
                            nachrichtService.zaehleUngeleseneNachrichten(
                                    user.getId(),
                                    freund.getId()
                            );

                    boolean stummgeschaltet =
                            stummschaltungService.istStummgeschaltet(
                                    user.getId(),
                                    freund.getId()
                            );

                    return new FreundAnzeige(
                            freund.getId(),
                            anzeigename,
                            profilbild,
                            freundschaft.getSeit(),
                            ungeleseneNachrichten,
                            stummgeschaltet
                    );
                })
                .toList();
    }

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
     * Zieht eine selbst gesendete, noch offene Anfrage zurück.
     */
    public void zieheAnfrageZurueck(Long anfrageId, User angemeldeterUser) {
        Freundschaftsanfrage anfrage = anfrageRepository.findById(anfrageId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!gleicherBenutzer(anfrage.getAbsender(), angemeldeterUser)) {
            throw new IllegalStateException(
                    "Du darfst diese Anfrage nicht zurückziehen."
            );
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException(
                    "Diese Anfrage ist nicht mehr offen."
            );
        }

        anfrageRepository.delete(anfrage);
    }

    private boolean gleicherBenutzer(User user1, User user2) {
        return user1 != null
                && user2 != null
                && user1.getId() != null
                && user1.getId().equals(user2.getId());
    }

    public void entferneFreund(Long eigenerUserId, Long freundId) {
        if (eigenerUserId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }

        if (eigenerUserId.equals(freundId)) {
            throw new IllegalArgumentException(
                    "Du kannst dich nicht selbst als Freund entfernen."
            );
        }

        userRepository.findById(eigenerUserId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Benutzer wurde nicht gefunden."
                        ));

        userRepository.findById(freundId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Freund wurde nicht gefunden."
                        ));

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
}
