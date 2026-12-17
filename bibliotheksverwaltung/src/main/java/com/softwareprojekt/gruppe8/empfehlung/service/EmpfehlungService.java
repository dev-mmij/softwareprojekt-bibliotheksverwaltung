package com.softwareprojekt.gruppe8.empfehlung.service;

import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.AlgorithmusInput;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Empfehlungsalgorithmus;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.FeedbackEintrag;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Verlauf;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.VerlaufEintrag;
import com.softwareprojekt.gruppe8.empfehlung.algorithmus.Vorschlag;
import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlung;
import com.softwareprojekt.gruppe8.empfehlung.entity.Empfehlungsfeedback;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungRepository;
import com.softwareprojekt.gruppe8.empfehlung.repository.EmpfehlungsfeedbackRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.service.AutorFollowService;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

/**
 * Verbindet den Empfehlungsalgorithmus mit Datenbank und Oberfläche. Der Service lädt die benötigten Daten,
 * lässt neue Empfehlungsrunden berechnen und speichert sie. Außerdem verwaltet er das Feedback zu
 * empfohlenen Büchern, das Zurücksetzen des Verlaufs und das Speichern empfohlener Bücher in der Bibliothek.
 * <p>
 * Nach außen gibt der Service nur {@link EmpfehlungDto}s weiter, um die View von den Entitäten loszulösen.
 *
 * @author Niklas Prell
 */
@Service
public class EmpfehlungService {

    /**
     * Protokolliert Ereignisse bei der Erzeugung von Empfehlungen.
     */
    private static final Logger LOG = LoggerFactory.getLogger(EmpfehlungService.class);

    private final BuchService buchService;
    private final BuchInfoCache buchInfoCache;
    private final EmpfehlungRepository empfehlungRepository;
    private final EmpfehlungsparameterService empfehlungsparameterService;
    private final EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository;
    private final LieblingsgenreService lieblingsgenreService;
    private final BibliothekService bibliothekService;
    private final AutorFollowService autorFollowService;
    private final BegruendungsFormulierer begruendungsFormulierer;
    private final Empfehlungsalgorithmus algorithmus;

    /**
     * Erzeugt den Service mit allen benötigten Abhängigkeiten.
     *
     * @param buchService                   lädt einzelne Bücher zum Speichern von Empfehlungen und für die Bibliothek
     * @param buchInfoCache                 liefert den zwischengespeicherten Buchkatalog für den Algorithmus
     * @param empfehlungRepository          Zugriff auf die Empfehlungen der Benutzer
     * @param empfehlungsparameterService   liefert die aktuellen Parameterwerte
     * @param empfehlungsfeedbackRepository Zugriff auf das Feedback der Benutzer zu den empfohlenen Büchern
     * @param lieblingsgenreService         liefert die Lieblingsgenres eines Benutzers
     * @param bibliothekService             liefert und ändert die Bücher in Bibliothek und Wunschliste
     * @param autorFollowService            liefert die Autoren, denen ein Benutzer folgt
     * @param begruendungsFormulierer       erzeugt die Begründungstexte der Empfehlungen
     */
    public EmpfehlungService(BuchService buchService, BuchInfoCache buchInfoCache,
                             EmpfehlungRepository empfehlungRepository, EmpfehlungsparameterService empfehlungsparameterService,
                             EmpfehlungsfeedbackRepository empfehlungsfeedbackRepository, LieblingsgenreService lieblingsgenreService, BibliothekService bibliothekService,
                             AutorFollowService autorFollowService, BegruendungsFormulierer begruendungsFormulierer) {
        this.buchService = buchService;
        this.buchInfoCache = buchInfoCache;
        this.empfehlungRepository = empfehlungRepository;
        this.empfehlungsparameterService = empfehlungsparameterService;
        this.empfehlungsfeedbackRepository = empfehlungsfeedbackRepository;
        this.lieblingsgenreService = lieblingsgenreService;
        this.bibliothekService = bibliothekService;
        this.autorFollowService = autorFollowService;
        this.begruendungsFormulierer = begruendungsFormulierer;
        algorithmus = new Empfehlungsalgorithmus(new Random());
    }

    /**
     * Berechnet die nächste Runde an Buchempfehlungen für einen Benutzer und speichert sie.
     *
     * @param benutzer Benutzer, für den die Empfehlungen erzeugt werden
     * @return neue Empfehlungen in der Reihenfolge ihrer Position (leer, wenn kein Buch infrage kommt)
     */
    @Transactional
    public List<EmpfehlungDto> erzeugeNaechsteEmpfehlungsrunde(User benutzer) {
        Verlauf verlauf = ladeVerlauf(benutzer);
        Set<Long> lieblingsgenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer);
        Set<Long> gefolgteAutoren = autorFollowService.ladeGefolgteAutorIds(benutzer.getId());
        Set<Long> ausgeschlosseneBuchIds = bibliothekService.ladeBuchIds(benutzer);
        int naechstePosition = ermittleNaechstePosition(benutzer);

        AlgorithmusInput input = new AlgorithmusInput(
                buchInfoCache.ladeBuecher(),
                verlauf,
                lieblingsgenres,
                gefolgteAutoren,
                ausgeschlosseneBuchIds,
                naechstePosition);

        List<Vorschlag> empfehlungsvorschlaege = algorithmus.generiereNaechsteEmpfehlungsrunde(input, empfehlungsparameterService.getAktuelleWerte());
        List<Empfehlung> empfehlungen = speichereVorschlaege(benutzer, empfehlungsvorschlaege);
        if (empfehlungen.isEmpty()) {
            LOG.info("Es sind keine neuen Empfehlungen für Benutzer {} verfügbar.", benutzer.getId());
        }
        return empfehlungen.stream()
                .map(empfehlung -> zuEmpfehlungDto(empfehlung, verlauf.aktuellesFeedback(empfehlung.getBuch().getId())))
                .toList();
    }

    /**
     * Speichert das Feedback eines Benutzers zum Buch einer Empfehlung. Das Feedback gilt für das Buch und
     * bleibt daher auch erhalten, wenn das Buch später erneut empfohlen wird. Bei {@code Feedback.NICHT_BEWERTET}
     * wird ein vorhandenes Feedback gelöscht. Zusammen mit dem Feedback wird der aktuelle Stand des Verlaufs
     * gespeichert, aus dem später das Alter einer Bewertung für den Verfall berechnet wird.
     *
     * @param empfehlungId ID der bewerteten Empfehlung
     * @param feedback     neues Feedback
     * @param benutzer     angemeldeter Benutzer
     * @throws NoSuchElementException wenn es keine Empfehlung mit dieser ID gibt
     * @throws AccessDeniedException  wenn die Empfehlung zu einem anderen Benutzer gehört
     */
    @Transactional
    public void speichereFeedback(Long empfehlungId, Feedback feedback, User benutzer) {
        Empfehlung empfehlung = empfehlungRepository.findById(empfehlungId)
                .orElseThrow(() -> new NoSuchElementException("Empfehlung mit der ID " + empfehlungId + " wurde nicht gefunden."));
        // Zusätzliche Absicherung, auch wenn die View nur eigene Empfehlungen anzeigt
        if (empfehlung.getBenutzer().getId().equals(benutzer.getId())) {
            Optional<Empfehlungsfeedback> vorhandenesFeedback =
                    empfehlungsfeedbackRepository.findByBenutzerAndBuch(empfehlung.getBenutzer(), empfehlung.getBuch());
            int bewertungsPosition = ermittleNaechstePosition(empfehlung.getBenutzer()) - 1;
            if (feedback == Feedback.NICHT_BEWERTET) {
                vorhandenesFeedback.ifPresent(empfehlungsfeedbackRepository::delete);
            } else if (vorhandenesFeedback.isPresent()) {
                vorhandenesFeedback.get().setFeedback(feedback);
                vorhandenesFeedback.get().setPosition(bewertungsPosition);
            } else {
                empfehlungsfeedbackRepository.save(
                        new Empfehlungsfeedback(empfehlung.getBenutzer(), empfehlung.getBuch(), feedback, bewertungsPosition));
            }
        } else {
            throw new AccessDeniedException("Empfehlung gehört nicht zum angemeldeten Benutzer.");
        }
    }

    /**
     * Lädt die zehn zuletzt erzeugten Empfehlungen eines Benutzers. Das ist die zuletzt angezeigte
     * Empfehlungsrunde, sofern sie vollständig ist. War sie kleiner, erscheinen auch Karten der vorherigen Runde.
     *
     * @param benutzer Benutzer, dessen Empfehlungen geladen werden
     * @return Empfehlungen in aufsteigender Reihenfolge ihrer Position (leer, wenn es noch keine gibt)
     */
    @Transactional
    public List<EmpfehlungDto> ladeLetzteEmpfehlungen(User benutzer) {
        Set<Long> ausgeschlosseneBuchIds = bibliothekService.ladeBuchIds(benutzer);
        Map<Long, Feedback> feedbackNachBuchId = ladeFeedbackNachBuchId(benutzer);
        List<Empfehlung> letzteEmpfehlungen = empfehlungRepository.findTop10ByBenutzerOrderByPositionDesc(benutzer).reversed();
        return letzteEmpfehlungen.stream()
                .filter(empfehlung -> !ausgeschlosseneBuchIds.contains(empfehlung.getBuch().getId()))
                .map(empfehlung -> zuEmpfehlungDto(empfehlung,
                        feedbackNachBuchId.getOrDefault(empfehlung.getBuch().getId(), Feedback.NICHT_BEWERTET)))
                .toList();
    }

    /**
     * Lädt eine Empfehlung und alle danach erzeugten Empfehlungen eines Benutzers.
     *
     * @param benutzer     Benutzer, dessen Empfehlungen geladen werden
     * @param empfehlungId ID der Empfehlung, bei der begonnen wird
     * @return Empfehlungen in aufsteigender Reihenfolge ihrer Position
     */
    @Transactional
    public List<EmpfehlungDto> ladeEmpfehlungenAb(User benutzer, Long empfehlungId) {
        Set<Long> ausgeschlosseneBuchIds = bibliothekService.ladeBuchIds(benutzer);
        Map<Long, Feedback> feedbackNachBuchId = ladeFeedbackNachBuchId(benutzer);
        return empfehlungRepository.findAllByBenutzerAndEmpfehlungIdGreaterThanEqualOrderByPosition(benutzer, empfehlungId).stream()
                .filter(empfehlung -> !ausgeschlosseneBuchIds.contains(empfehlung.getBuch().getId()))
                .map(empfehlung -> zuEmpfehlungDto(empfehlung,
                        feedbackNachBuchId.getOrDefault(empfehlung.getBuch().getId(), Feedback.NICHT_BEWERTET)))
                .toList();
    }

    /**
     * Löscht alle vergangenen Empfehlungen eines Benutzers und sein Feedback zu den empfohlenen Büchern.
     * Die Lieblingsgenres bleiben dabei erhalten.
     *
     * @param benutzer Benutzer, dessen Empfehlungen und Feedback gelöscht werden
     */
    @Transactional
    public void setzeVerlaufZurueck(User benutzer) {
        empfehlungsfeedbackRepository.deleteAllByBenutzer(benutzer);
        empfehlungRepository.deleteAllByBenutzer(benutzer);
    }

    /**
     * Speichert ein empfohlenes Buch mit dem Status {@code Lesestatus.MOECHTE_ICH_LESEN} in der Bibliothek des Benutzers.
     *
     * @param benutzer Benutzer, in dessen Bibliothek das Buch gespeichert wird
     * @param buchId   ID des Buches
     * @throws NoSuchElementException wenn es kein Buch mit der buchId gibt
     */
    @Transactional
    public void speichereInBibliothek(User benutzer, Long buchId) {
        if (!bibliothekService.ladeBuchIdsInBibliothek(benutzer).contains(buchId)) {
            Buch buch = buchService.findById(buchId).orElseThrow();
            bibliothekService.buchHinzufuegen(benutzer, buch, Lesestatus.MOECHTE_ICH_LESEN);
        }
    }

    /**
     * Entfernt ein empfohlenes Buch aus der Bibliothek des Benutzers.
     *
     * @param benutzer Benutzer, aus dessen Bibliothek das Buch entfernt wird
     * @param buchId   ID des Buches
     * @throws NoSuchElementException wenn es kein Buch mit dieser ID gibt
     */
    @Transactional
    public void entferneAusBibliothek(User benutzer, Long buchId) {
        if (bibliothekService.ladeBuchIdsInBibliothek(benutzer).contains(buchId)) {
            Buch buch = buchService.findById(buchId).orElseThrow();
            bibliothekService.buchEntfernen(benutzer, buch);
        }
    }

    /**
     * Wandelt eine Empfehlung-Entity in einen {@link VerlaufEintrag} für den Verlauf um.
     *
     * @param empfehlung umzuwandelnde Empfehlung
     * @return VerlaufEintrag mit Buch-ID und Position der Empfehlung
     */
    private VerlaufEintrag zuVerlaufEintrag(Empfehlung empfehlung) {
        return new VerlaufEintrag(empfehlung.getBuch().getId(), empfehlung.getPosition());
    }

    /**
     * Wandelt eine Empfehlungsfeedback-Entity in einen {@link FeedbackEintrag} für den Verlauf um.
     *
     * @param feedback umzuwandelndes Feedback
     * @return FeedbackEintrag mit Buch-ID, Feedback und Position der Bewertung
     */
    private FeedbackEintrag zuFeedbackEintrag(Empfehlungsfeedback feedback) {
        return new FeedbackEintrag(feedback.getBuch().getId(), feedback.getFeedback(), feedback.getPosition());
    }

    /**
     * Wandelt eine Empfehlung-Entity in ein {@link EmpfehlungDto} für die Anzeige auf der Empfehlungsseite um.
     *
     * @param empfehlung umzuwandelnde Empfehlung
     * @param feedback   aktuelles Feedback des Benutzers zum Buch der Empfehlung
     * @return EmpfehlungDto mit den Daten der Empfehlung und des empfohlenen Buches
     */
    private EmpfehlungDto zuEmpfehlungDto(Empfehlung empfehlung, Feedback feedback) {
        List<String> autorenNamen = new ArrayList<>();
        List<String> genreBezeichnungen = new ArrayList<>();
        for (Autor autor : empfehlung.getBuch().getAutoren()) {
            autorenNamen.add(autor.getName());
        }
        for (Genre genre : empfehlung.getBuch().getGenres()) {
            genreBezeichnungen.add(genre.getBezeichnung());
        }
        return new EmpfehlungDto(empfehlung.getEmpfehlungId(), empfehlung.getBuch().getId(), empfehlung.getBuch().getTitel(),
                empfehlung.getBuch().getIsbn(), autorenNamen, genreBezeichnungen, empfehlung.getBuch().getCoverUrl(),
                empfehlung.getGrund(), feedback, empfehlung.istExploration());
    }

    /**
     * Lädt das Feedback eines Benutzers und ordnet es der Buch-ID zu.
     *
     * @param benutzer Benutzer, dessen Feedback geladen wird
     * @return Feedback des Benutzers, zugeordnet von Buch-ID (leer, wenn er noch nichts bewertet hat)
     */
    private Map<Long, Feedback> ladeFeedbackNachBuchId(User benutzer) {
        Map<Long, Feedback> feedbackNachBuchId = new HashMap<>();
        for (Empfehlungsfeedback feedback : empfehlungsfeedbackRepository.findAllByBenutzer(benutzer)) {
            feedbackNachBuchId.put(feedback.getBuch().getId(), feedback.getFeedback());
        }
        return feedbackNachBuchId;
    }

    /**
     * Lädt alle bisherigen Empfehlungen und das Feedback eines Benutzers als {@link Verlauf} für den Algorithmus.
     *
     * @param benutzer Benutzer, dessen Verlauf geladen wird
     * @return Verlauf des Benutzers (leer, wenn er noch keine Empfehlungen erhalten hat)
     */
    private Verlauf ladeVerlauf(User benutzer) {
        List<VerlaufEintrag> verlaufEintraege = empfehlungRepository.findAllByBenutzer(benutzer).stream()
                .map(this::zuVerlaufEintrag).toList();
        List<FeedbackEintrag> feedbackEintraege = empfehlungsfeedbackRepository.findAllByBenutzer(benutzer).stream()
                .map(this::zuFeedbackEintrag).toList();
        return new Verlauf(verlaufEintraege, feedbackEintraege);
    }

    /**
     * Ermittelt die Position, die die nächste Empfehlung im Verlauf eines Benutzers erhalten soll.
     *
     * @param benutzer Benutzer, für den die nächste Position bestimmt wird
     * @return Position nach der neuesten Empfehlung (1, wenn es noch keine Empfehlung gibt)
     */
    private int ermittleNaechstePosition(User benutzer) {
        return empfehlungRepository.findTopByBenutzerOrderByPositionDesc(benutzer)
                .map(letzteEmpfehlung -> letzteEmpfehlung.getPosition() + 1).orElse(1);
    }

    /**
     * Speichert die Vorschläge einer Empfehlungsrunde als Empfehlungen in der Datenbank.
     * Dafür werden nur die vorgeschlagenen Bücher einzeln geladen. Wurde ein Buch inzwischen gelöscht,
     * wird der Vorschlag übersprungen und der {@link BuchInfoCache} geleert, damit die nächste Runde
     * mit dem aktuellen Katalog arbeitet.
     *
     * @param benutzer    Benutzer, für den die Vorschläge gespeichert werden
     * @param vorschlaege vom Algorithmus berechnete Vorschläge
     * @return gespeicherte Empfehlungen in der Reihenfolge der Vorschläge
     */
    private List<Empfehlung> speichereVorschlaege(User benutzer, List<Vorschlag> vorschlaege) {
        List<Empfehlung> empfehlungen = new ArrayList<>();
        for (Vorschlag vorschlag : vorschlaege) {
            Optional<Buch> buch = buchService.findById(vorschlag.buchId());
            if (buch.isPresent()) {
                String begruendung = begruendungsFormulierer.formuliere(vorschlag.begruendung());
                empfehlungen.add(new Empfehlung(benutzer, buch.get(), begruendung, vorschlag.score(),
                        vorschlag.position(), vorschlag.istExploration()));
            } else {
                LOG.warn("Buch {} ist nicht mehr vorhanden, der Cache wird neu geladen.", vorschlag.buchId());
                buchInfoCache.leere();
            }
        }
        empfehlungRepository.saveAll(empfehlungen);
        return empfehlungen;
    }
}
