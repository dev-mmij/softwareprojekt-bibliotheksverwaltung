package com.softwareprojekt.gruppe8.bibliothek.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.repository.BibliothekseintragRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.RegalRepository;
import com.softwareprojekt.gruppe8.bibliothek.repository.WunschlisteneintragRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.softwareprojekt.gruppe8.tagebuch.service.ChallengeService;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class BibliothekService {

    private final BibliothekseintragRepository eintragRepository;
    private final RegalRepository regalRepository;
    private final WunschlisteneintragRepository wunschlisteRepository;
    private final ChallengeService challengeService;

    public BibliothekService(BibliothekseintragRepository eintragRepository,
                             RegalRepository regalRepository,
                             WunschlisteneintragRepository wunschlisteRepository,
                             ChallengeService challengeService) {
        this.eintragRepository = eintragRepository;
        this.regalRepository = regalRepository;
        this.wunschlisteRepository = wunschlisteRepository;
        this.challengeService = challengeService;
    }



    //Lesen

    @Transactional(readOnly = true)
    public List<Bibliothekseintrag> getBibliothek(User benutzer) {
        return eintragRepository.findByBenutzer(benutzer);
    }

    @Transactional(readOnly = true)
    public List<Bibliothekseintrag> getReadlist(User benutzer) {
        return eintragRepository.findByBenutzerAndLesestatusOrderByReadlistPositionAsc(
                benutzer, Lesestatus.MOECHTE_ICH_LESEN);
    }

    @Transactional(readOnly = true)
    public boolean istInBibliothek(User benutzer, Buch buch) {
        return eintragRepository.existsByBenutzerAndBuch(benutzer, buch);
    }

    @Transactional(readOnly = true)
    public Set<Long> ladeBuchIdsInBibliothek(User benutzer) {
        return eintragRepository.findBuchIdsByBenutzer(benutzer);
    }

    @Transactional(readOnly = true)
    public Set<Long> ladeBuchIdsAufWunschliste(User benutzer) {
        return wunschlisteRepository.findBuchIdsByBenutzer(benutzer);
    }

    // alle Bücher die der Benutzer irgendwo gespeichert hat (Bibliothek oder Wunschliste)
    @Transactional(readOnly = true)
    public Set<Long> ladeBuchIds(User benutzer) {
        Set<Long> ids = new HashSet<>(ladeBuchIdsInBibliothek(benutzer));
        ids.addAll(ladeBuchIdsAufWunschliste(benutzer));
        return ids;
    }

    //Hinzufuegen
    public Bibliothekseintrag buchHinzufuegen(User benutzer, Buch buch, Lesestatus lesestatus) {
        // ohne Datum: "Gelesen am" wird wie bisher auf heute gesetzt
        return buchHinzufuegen(benutzer, buch, lesestatus, null);
    }

    // wie oben, zusätzlich kann man bei "Gelesen" das Datum selbst wählen (auch in der Vergangenheit)
    public Bibliothekseintrag buchHinzufuegen(User benutzer, Buch buch, Lesestatus lesestatus, LocalDate gelesenAm) {
        if (eintragRepository.existsByBenutzerAndBuch(benutzer, buch)) {
            throw new IllegalStateException("Dieses Buch ist bereits in deiner Bibliothek.");
        }
        if (gelesenAm != null && gelesenAm.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Das Datum darf nicht in der Zukunft liegen.");
        }

        // Ein Buch steht entweder auf der Wunschliste oder in der Bibliothek
        wunschlisteRepository.deleteByBenutzerAndBuch(benutzer, buch);

        Bibliothekseintrag eintrag = new Bibliothekseintrag();
        eintrag.setBenutzer(benutzer);
        eintrag.setBuch(buch);
        eintrag.setHinzugefuegtAm(LocalDate.now());
        statusAnwenden(eintrag, lesestatus);

        // statusAnwenden setzt "beendet am" auf heute, hier mit dem gewählten Datum überschreiben
        if (lesestatus == Lesestatus.GELESEN && gelesenAm != null) {
            eintrag.setBeendetAm(gelesenAm);
        }

        return eintragRepository.save(eintrag);
    }

    //Lesestatus
    public Bibliothekseintrag lesestatusAendern(User benutzer, Long eintragId, Lesestatus neuerStatus) {
        Bibliothekseintrag eintrag = eintragDesBenutzersLaden(benutzer, eintragId);
        Lesestatus alterStatus = eintrag.getLesestatus();

        if (alterStatus == neuerStatus) {
            return eintrag;
        }

        statusAnwenden(eintrag, neuerStatus);
        Bibliothekseintrag gespeichert = eintragRepository.save(eintrag);

        // Wenn ein Buch die Readlist verlässt, Lücken in der Reihenfolge schliessen
        if (alterStatus == Lesestatus.MOECHTE_ICH_LESEN) {
            readlistNeuNummerieren(benutzer);
        }

        // Prüft die Challenges nach dem erfolgreichen Abschluss eines Buches.
        if (neuerStatus == Lesestatus.GELESEN) {
            eintragRepository.flush();
            challengeService.pruefeAbschluesse(benutzer.getId());
        }

        return gespeichert;
    }

    //Readlist-Reihenfolge
    // bekommt von der View die IDs in der neuen Reihenfolge und vergibt die Positionen neu
    public void readlistReihenfolgeAendern(User benutzer, List<Long> eintragIdsInNeuerReihenfolge) {
        List<Bibliothekseintrag> readlist = getReadlist(benutzer);
        Map<Long, Bibliothekseintrag> nachId = readlist.stream()
                .collect(Collectors.toMap(Bibliothekseintrag::getId, Function.identity()));

        // sicherheitshalber prüfen ob die IDs auch wirklich alle zur Readlist gehören
        if (nachId.size() != eintragIdsInNeuerReihenfolge.size()
                || !nachId.keySet().containsAll(eintragIdsInNeuerReihenfolge)) {
            throw new IllegalArgumentException("Die neue Reihenfolge passt nicht zur Readlist.");
        }

        // kein save() nötig, Hibernate merkt die Änderung selbst und speichert am Ende
        for (int i = 0; i < eintragIdsInNeuerReihenfolge.size(); i++) {
            nachId.get(eintragIdsInNeuerReihenfolge.get(i)).setReadlistPosition(i + 1);
        }
    }

    //Entfernen
    public void buchEntfernen(User benutzer, Long eintragId) {
        Bibliothekseintrag eintrag = eintragDesBenutzersLaden(benutzer, eintragId);
        boolean warAufReadlist = eintrag.getLesestatus() == Lesestatus.MOECHTE_ICH_LESEN;

        // Zuerst aus allen Regalen nehmen, sonst verweist regal_eintrag noch darauf
        for (Regal regal : regalRepository.findByBenutzerOrderByNameAsc(benutzer)) {
            regal.getEintraege().remove(eintrag);
        }

        eintragRepository.delete(eintrag);

        if (warAufReadlist) {
            readlistNeuNummerieren(benutzer);
        }
    }

    // fuer andere Bereiche, die nur das Buch kennen und nicht die eintragId
    public void buchEntfernen(User benutzer, Buch buch) {
        Bibliothekseintrag eintrag = eintragRepository.findByBenutzerAndBuch(benutzer, buch)
                .orElseThrow(() -> new IllegalArgumentException("Dieses Buch ist nicht in deiner Bibliothek."));
        buchEntfernen(benutzer, eintrag.getId());
    }

    //Hilfsmethoden
    // lädt den Eintrag und prüft ob er wirklich dem eingeloggten Benutzer gehört
    // public weil der RegalService die Methode auch braucht
    public Bibliothekseintrag eintragDesBenutzersLaden(User benutzer, Long eintragId) {
        Bibliothekseintrag eintrag = eintragRepository.findById(eintragId)
                .orElseThrow(() -> new IllegalArgumentException("Bibliothekseintrag nicht gefunden."));

        if (!eintrag.getBenutzer().getId().equals(benutzer.getId())) {
            throw new IllegalStateException("Dieser Eintrag gehoert nicht zu deiner Bibliothek.");
        }
        return eintrag;
    }

    //Setzt den Status und alles, was automatisch dazugehoert (Daten, Readlist-Position)
    private void statusAnwenden(Bibliothekseintrag eintrag, Lesestatus neuerStatus) {
        LocalDate heute = LocalDate.now();

        // Position berechnen, BEVOR der neue Status gesetzt wird (sonst zählt sich der Eintrag selbst mit)
        Integer neuePosition = null;
        if (neuerStatus == Lesestatus.MOECHTE_ICH_LESEN) {
            long anzahl = eintragRepository.countByBenutzerAndLesestatus(
                    eintrag.getBenutzer(), Lesestatus.MOECHTE_ICH_LESEN);
            neuePosition = (int) anzahl + 1;
        }

        eintrag.setLesestatus(neuerStatus);
        eintrag.setReadlistPosition(neuePosition);

        if (neuerStatus == Lesestatus.LESE_ICH_GERADE) {
            if (eintrag.getBegonnenAm() == null) {
                eintrag.setBegonnenAm(heute);
            }
            eintrag.setBeendetAm(null); // falls ein Buch erneut gelesen wird
        }

        if (neuerStatus == Lesestatus.GELESEN || neuerStatus == Lesestatus.ABGEBROCHEN) {
            eintrag.setBeendetAm(heute);
        }
    }

    // wenn ein Buch von der Readlist weg ist, die Nummern wieder lückenlos auf 1, 2, 3, usw. setzen
    private void readlistNeuNummerieren(User benutzer) {
        List<Bibliothekseintrag> readlist = getReadlist(benutzer);
        for (int i = 0; i < readlist.size(); i++) {
            readlist.get(i).setReadlistPosition(i + 1);
        }
    }
}