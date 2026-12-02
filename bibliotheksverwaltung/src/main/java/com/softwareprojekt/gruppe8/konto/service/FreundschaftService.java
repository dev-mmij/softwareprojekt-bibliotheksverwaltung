package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Anfragestatus;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftsanfrageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class FreundschaftService {

    private final FreundschaftRepository freundschaftRepository;
    private final FreundschaftsanfrageRepository anfrageRepository;

    public FreundschaftService(
            FreundschaftRepository freundschaftRepository,
            FreundschaftsanfrageRepository anfrageRepository
    ) {
        this.freundschaftRepository = freundschaftRepository;
        this.anfrageRepository = anfrageRepository;
    }

    public Freundschaftsanfrage sendeAnfrage(User absender, User empfaenger) {
        if (absender == null || empfaenger == null) {
            throw new IllegalArgumentException("Absender und Empfänger müssen angegeben sein.");
        }

        if (absender.equals(empfaenger)) {
            throw new IllegalArgumentException("Du kannst dir selbst keine Anfrage senden.");
        }

        boolean bereitsFreunde =
                freundschaftRepository.existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
                        absender, empfaenger, empfaenger, absender
                );

        if (bereitsFreunde) {
            throw new IllegalStateException("Diese Nutzer sind bereits befreundet.");
        }

        if (anfrageRepository.existsByAbsenderAndEmpfaengerAndStatus(
                absender, empfaenger, Anfragestatus.AUSSTEHEND
        )) {
            throw new IllegalStateException("Eine Anfrage wurde bereits gesendet.");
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
                empfaenger, Anfragestatus.AUSSTEHEND
        );
    }

    @Transactional(readOnly = true)
    public List<Freundschaft> findeFreunde(User user) {
        return freundschaftRepository.findByNutzer1OrNutzer2(user, user);
    }

    public Freundschaft akzeptiereAnfrage(Long anfrageId, User angemeldeterUser) {
        Freundschaftsanfrage anfrage = anfrageRepository.findById(anfrageId)
                .orElseThrow(() -> new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!anfrage.getEmpfaenger().equals(angemeldeterUser)) {
            throw new IllegalStateException("Du darfst diese Anfrage nicht annehmen.");
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException("Diese Anfrage ist nicht mehr offen.");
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
                .orElseThrow(() -> new IllegalArgumentException("Anfrage nicht gefunden."));

        if (!anfrage.getEmpfaenger().equals(angemeldeterUser)) {
            throw new IllegalStateException("Du darfst diese Anfrage nicht ablehnen.");
        }

        if (anfrage.getStatus() != Anfragestatus.AUSSTEHEND) {
            throw new IllegalStateException("Diese Anfrage ist nicht mehr offen.");
        }

        anfrage.setStatus(Anfragestatus.ABGELEHNT);
        anfrageRepository.save(anfrage);
    }
}