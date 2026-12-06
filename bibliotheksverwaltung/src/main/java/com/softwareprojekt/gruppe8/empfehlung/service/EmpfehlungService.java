package com.softwareprojekt.gruppe8.empfehlung.service;


import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.*;
import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class EmpfehlungService {

    private final BuchRepository buchRepository;
    private final EmpfehlungRepository empfehlungRepository;
    private final EmpfehlungsparameterService empfehlungsparameterService;
    private final LieblingsgenreService lieblingsgenreService;
    private final BibliothekService bibliothekService;
    private final BegruendungsFormulierer begruendungsFormulierer;



    private final Empfehlungsalgorithmus algorithmus;

    public EmpfehlungService(BuchRepository buchRepository, EmpfehlungRepository empfehlungRepository, EmpfehlungsparameterService empfehlungsparameterService,
                             LieblingsgenreService lieblingsgenreService, BibliothekService bibliothekService, BegruendungsFormulierer begruendungsFormulierer) {
        this.buchRepository = buchRepository;
        this.empfehlungRepository = empfehlungRepository;
        this.empfehlungsparameterService = empfehlungsparameterService;
        this.lieblingsgenreService = lieblingsgenreService;
        this.bibliothekService = bibliothekService;
        this.begruendungsFormulierer = begruendungsFormulierer;
        algorithmus = new Empfehlungsalgorithmus(new Random());
    }

    @Transactional
    public List<EmpfehlungDto> erzeugeNaechsteEmpfehlungsrunde(User benutzer) {
        Map<Long, Buch> buecherNachId = ladeBuecherNachId(); //Zum Zurueckuebersetzen in Buecher
        Verlauf verlauf = ladeVerlauf(benutzer);
        Set<Long> lieblingsgenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer);
        Set<Long> ausgeschlosseneBuchIds = bibliothekService.ladeBuchIds(benutzer);
        int naechstePosition = ermittleNaechstePosition(benutzer);

        AlgorithmusInput input = new AlgorithmusInput(
                buecherNachId.values().stream().map(this::zuBuchInfo).toList(),
                verlauf,
                lieblingsgenres,
                Set.of(),
                ausgeschlosseneBuchIds,
                naechstePosition);

        List<Vorschlag> empfehlungsvorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, empfehlungsparameterService.getAktuelleWerte());
        List<Empfehlung> empfehlungen = speichereVorschlaege(benutzer, verlauf, buecherNachId, empfehlungsvorschlaege);
        return empfehlungen.stream().map(this::zuEmpfehlungsdaten).toList();
    }

    @Transactional
    public void speichereFeedback(Long empfehlungId, Feedback feedback, User benutzer) {
        Empfehlung empfehlung = empfehlungRepository.findById(empfehlungId).orElseThrow(() -> new NoSuchElementException("Empfehlung mit der ID " + empfehlungId + " wurde nicht gefunden."));
        if (empfehlung.getBenutzer().getId().equals(benutzer.getId())) {
            List<Empfehlung> alleEmpfehlungen = empfehlungRepository.findAllByBenutzerAndBuch(empfehlung.getBenutzer(), empfehlung.getBuch());
            for (Empfehlung andereEmpfehlung : alleEmpfehlungen) {
                andereEmpfehlung.setFeedback(feedback);
            }
        } else {
            throw new AccessDeniedException("Empfehlung gehört nicht zum angemeldeten Benutzer.");
        }
    }

    @Transactional
    public List<EmpfehlungDto> ladeLetzteEmpfehlungen(User benutzer) {
        Set<Long> ausgeschlosseneBuchIds = bibliothekService.ladeBuchIds(benutzer);
        List<Empfehlung> letzteEmpfehlungen = empfehlungRepository.findTop10ByBenutzerOrderByPositionDesc(benutzer).reversed();
        return letzteEmpfehlungen.stream()
                .filter(empfehlung -> !ausgeschlosseneBuchIds.contains(empfehlung.getBuch().getId()))
                .map(this::zuEmpfehlungsdaten)
                .toList();
    }

    @Transactional
    public void setzeVerlaufZurueck(User benutzer) {
        empfehlungRepository.deleteAllByBenutzer(benutzer);
    }

    @Transactional
    public void speichereInBibliothek(User benutzer, Long buchId) {
        if(!bibliothekService.ladeBuchIds(benutzer).contains(buchId)) {
            Buch buch = buchRepository.findById(buchId).orElseThrow();
            bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.MOECHTE_ICH_LESEN);
        }
    }

    @Transactional
    public void entferneAusBibliothek(User benutzer, Long buchId) {
        if(bibliothekService.ladeBuchIds(benutzer).contains(buchId)) {
            Buch buch = buchRepository.findById(buchId).orElseThrow();
            bibliothekService.buchEntfernen(benutzer, buch);
        }
    }

    private BuchInfo zuBuchInfo(Buch buch) {
        Map<Long, String> genres = new HashMap<>();
        Map<Long, String> autoren = new HashMap<>();
        for (Genre genre : buch.getGenres()) {
            genres.put(genre.getId(), genre.getBezeichnung());
        }
        for (Autor autor : buch.getAutoren()) {
            autoren.put(autor.getId(), autor.getName());
        }
        return new BuchInfo(buch.getId(), buch.getTitel(), genres, autoren);
    }

    private VerlaufEintrag zuVerlaufEintrag(Empfehlung empfehlung) {
        return new VerlaufEintrag(empfehlung.getBuch().getId(), empfehlung.getPosition(), empfehlung.getFeedback());
    }

    private EmpfehlungDto zuEmpfehlungsdaten(Empfehlung empfehlung) {
        List<String> autorenNamen = new ArrayList<>();
        List<String> genreBezeichnungen = new ArrayList<>();
        for (Autor autor : empfehlung.getBuch().getAutoren()) {
            autorenNamen.add(autor.getName());
        }
        for (Genre genre : empfehlung.getBuch().getGenres()) {
            genreBezeichnungen.add(genre.getBezeichnung());
        }
        return new EmpfehlungDto(empfehlung.getEmpfehlungId(), empfehlung.getBuch().getId(), empfehlung.getBuch().getTitel(),
                autorenNamen, genreBezeichnungen, empfehlung.getBuch().getCoverUrl(),
                empfehlung.getGrund(), empfehlung.getFeedback(), empfehlung.istExploration());
    }

    private Map<Long, Buch> ladeBuecherNachId() {
        List<Buch> alleBuecher = buchRepository.findAll();
        Map<Long, Buch> buecherNachId = new HashMap<>();
        for (Buch buch : alleBuecher) {
            buecherNachId.put(buch.getId(), buch);
        }
        return buecherNachId;
    }

    private Verlauf ladeVerlauf(User benutzer) {
        return new Verlauf(empfehlungRepository.findAllByBenutzer(benutzer).stream().map(this::zuVerlaufEintrag).toList());
    }

    private int ermittleNaechstePosition(User benutzer) {
        return empfehlungRepository.findTopByBenutzerOrderByPositionDesc(benutzer)
                .map(letzteEmpfehlung -> letzteEmpfehlung.getPosition() + 1).orElse(1); //Liefert die naechste Position, oder 1 bei keiner Empfehlung
    }

    private List<Empfehlung> speichereVorschlaege(User benutzer, Verlauf verlauf, Map<Long, Buch> buecherNachId, List<Vorschlag> vorschlaege) {
        List<Empfehlung> empfehlungen = new ArrayList<>();

        for (Vorschlag vorschlag : vorschlaege) {
            String begruendung = begruendungsFormulierer.formuliere(vorschlag.begruendung());
            empfehlungen.add(new Empfehlung(benutzer, buecherNachId.get(vorschlag.buchId()), begruendung, verlauf.aktuellesFeedback(vorschlag.buchId()), vorschlag.score(),
                    vorschlag.position(), vorschlag.istExploration()));
        }
        empfehlungRepository.saveAll(empfehlungen);
        return empfehlungen;
    }
}
