package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.StummschaltungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class StummschaltungService {

    private final StummschaltungRepository stummschaltungRepository;
    private final UserRepository userRepository;

    public StummschaltungService(
            StummschaltungRepository stummschaltungRepository,
            UserRepository userRepository
    ) {
        this.stummschaltungRepository = stummschaltungRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public boolean istStummgeschaltet(Long nutzerId, Long freundId) {
        return stummschaltungRepository
                .existsByNutzer_IdAndFreund_Id(nutzerId, freundId);
    }

    public boolean umschalten(Long nutzerId, Long freundId) {
        if (nutzerId == null || freundId == null) {
            throw new IllegalArgumentException("Benutzer oder Freund fehlt.");
        }
        if (nutzerId.equals(freundId)) {
            throw new IllegalArgumentException(
                    "Du kannst dich nicht selbst stummschalten."
            );
        }

        var vorhandeneStummschaltung =
                stummschaltungRepository.findByNutzer_IdAndFreund_Id(
                        nutzerId,
                        freundId
                );

        if (vorhandeneStummschaltung.isPresent()) {
            stummschaltungRepository.delete(vorhandeneStummschaltung.get());
            return false;
        }

        User nutzer = userRepository.findById(nutzerId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Benutzer wurde nicht gefunden."
                        ));

        User freund = userRepository.findById(freundId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Freund wurde nicht gefunden."
                        ));

        stummschaltungRepository.save(new Stummschaltung(nutzer, freund));
        return true;
    }
}