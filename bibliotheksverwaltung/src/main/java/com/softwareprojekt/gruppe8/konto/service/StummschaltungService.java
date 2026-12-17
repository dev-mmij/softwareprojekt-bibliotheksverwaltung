package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Stummschaltung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.StummschaltungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.Set;

@Service
@Transactional(readOnly = true)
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

    public boolean istStummgeschaltet(Long nutzerId, Long freundId) {
        if (nutzerId == null || freundId == null) {
            return false;
        }

        return stummschaltungRepository
                .existsByNutzer_IdAndFreund_Id(nutzerId, freundId);
    }

    public Set<Long> stummgeschalteteIds(
            Long nutzerId,
            Collection<Long> freundIds
    ) {
        if (nutzerId == null
                || freundIds == null
                || freundIds.isEmpty()) {
            return Set.of();
        }

        return stummschaltungRepository.findeStummgeschalteteIds(
                nutzerId, freundIds
        );
    }

    @Transactional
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

        // getReferenceById liefert einen Proxy: der Fremdschluessel steht
        // fest, es braucht kein SELECT fuer Nutzer und Freund.
        User nutzer = userRepository.getReferenceById(nutzerId);
        User freund = userRepository.getReferenceById(freundId);

        stummschaltungRepository.save(new Stummschaltung(nutzer, freund));
        return true;
    }

    /**
     * Prueft, ob ueberhaupt eine Stummschaltung des Nutzers existiert.
     * Aufrufer entscheiden danach ueber die Darstellung.
     */
    public boolean hatStummschaltungen(Long nutzerId) {
        if (nutzerId == null) {
            return false;
        }

        return stummschaltungRepository.existsByNutzer_Id(nutzerId);
    }
}
