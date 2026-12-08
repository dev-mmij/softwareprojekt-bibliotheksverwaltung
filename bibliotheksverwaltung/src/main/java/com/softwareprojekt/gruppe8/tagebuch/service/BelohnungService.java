//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.tagebuch.domain.ChallengeBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.repository.ChallengeBelohnungRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import com.softwareprojekt.gruppe8.tagebuch.domain.LeseserieBelohnung;
import com.softwareprojekt.gruppe8.tagebuch.repository.LeseserieBelohnungRepository;
import com.softwareprojekt.gruppe8.tagebuch.repository.TagebucheintragRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import java.util.Comparator;
import java.time.LocalDate;
import java.time.YearMonth;

// Geschäftslogik für Challenge-Belohnungen
@Service
public class BelohnungService {

    private final ChallengeBelohnungRepository belohnungRepository;
    private final LeseserieBelohnungRepository serieRepository;
    private final TagebucheintragRepository tagebuchRepository;
    private final AuthenticatedUser authenticatedUser;

    // Initialisiert BelohnungService.
    public BelohnungService(
            ChallengeBelohnungRepository belohnungRepository, LeseserieBelohnungRepository serieRepository, TagebucheintragRepository tagebuchRepository, AuthenticatedUser authenticatedUser) {

        this.belohnungRepository = belohnungRepository;
        this.serieRepository = serieRepository;
        this.tagebuchRepository = tagebuchRepository;
        this.authenticatedUser = authenticatedUser;
    }

    // Alle Belohnungen

    @Transactional(readOnly = true)
    public List<ChallengeBelohnung> findeBelohnungen(
            Long benutzerId) {

        pruefeBenutzerId(benutzerId);

        return belohnungRepository
                .findByBenutzerId(benutzerId);
    }

// Prüft ob eine Belohnung schon vorhanden ist

    @Transactional(readOnly = true)
    public boolean hatBelohnungErhalten(
            Long benutzerId,
            Long challengeId) {

        pruefeBenutzerId(benutzerId);

        if (challengeId == null) {
            throw new IllegalArgumentException(
                    "Die Challenge-ID darf nicht leer sein."
            );
        }

        return belohnungRepository
                .existsByBenutzerIdAndLesechallenge_Id(
                        benutzerId,
                        challengeId
                );
    }

    // Gesamtpunkte berechnen
    @Transactional(readOnly = true)
    public int berechneGesamtpunkte(Long benutzerId) {

        pruefeBenutzerId(benutzerId);

        List<ChallengeBelohnung> belohnungen =
                belohnungRepository
                        .findByBenutzerId(benutzerId);

        return (int) summierePunkte(belohnungen);
    }


    @Transactional(readOnly = true)
    public long zaehleAbzeichen(Long benutzerId) {

        pruefeBenutzerId(benutzerId);

        return zaehleAbzeichen(belohnungRepository.findByBenutzerId(benutzerId));
    }


    @Transactional(readOnly = true)
    public List<ChallengeBelohnung> findeChallengeBelohnungen(
            Long challengeId) {

        if (challengeId == null) {
            throw new IllegalArgumentException(
                    "Die Challenge-ID darf nicht leer sein."
            );
        }

        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getAuthorities().stream().noneMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()))) {
            throw new org.springframework.security.access.AccessDeniedException("Nur Administratoren dürfen fremde Belohnungen einsehen.");
        }
        return belohnungRepository
                .findByLesechallenge_Id(challengeId);
    }


    // Prüft die ID und die Identität des angemeldeten Benutzers.
    private void pruefeBenutzerId(Long benutzerId) {

        if (benutzerId == null || benutzerId <= 0) {
            throw new IllegalArgumentException(
                    "Eine gültige Benutzer-ID ist erforderlich."
            );
        }
        pruefeEigenenBenutzer(benutzerId);
    }

    // Lädt die Belohnungen in absteigender Reihenfolge.
    @Transactional(readOnly = true)
    public List<ChallengeBelohnung> findeSortierteBelohnungen(Long benutzerId) {
        return findeBelohnungen(benutzerId).stream()
                .sorted(Comparator.comparing(ChallengeBelohnung::getVergebenAm)
                        .thenComparing(ChallengeBelohnung::getId).reversed()).toList();
    }

    // Filtert die Belohnungen nach Jahr, Monat oder Tag.
    public List<ChallengeBelohnung> filtereBelohnungen(List<ChallengeBelohnung> belohnungen,
                                                       Integer jahr, YearMonth monat, LocalDate tag) {
        return belohnungen.stream()
                .filter(b -> jahr == null || b.getVergebenAm().getYear() == jahr)
                .filter(b -> monat == null || YearMonth.from(b.getVergebenAm()).equals(monat))
                .filter(b -> tag == null || tag.equals(b.getVergebenAm())).toList();
    }

    // Summiert die tatsächlich vergebenen Punkte im ausgewählten Zeitraum.
    public long summierePunkte(List<ChallengeBelohnung> belohnungen) {
        return belohnungen.stream().mapToLong(b -> b.getPunkte() == null ? 0 : b.getPunkte()).sum();
    }

    // Prüft, ob die Belohnung ein Abzeichen enthält.
    public boolean hatAbzeichen(ChallengeBelohnung belohnung) {
        return belohnung.getAbzeichenName() != null && !belohnung.getAbzeichenName().isBlank();
    }

    // Zählt die Abzeichen im ausgewählten Zeitraum.
    public long zaehleAbzeichen(List<ChallengeBelohnung> belohnungen) {
        return belohnungen.stream().filter(this::hatAbzeichen).count();
    }


    // Definiert die Meilensteine der Leseserie.
    public record Stufe(int tage, String name, String symbol) {
        // Berechnet die Punkte der Stufe.
        public int punkte() { return tage * 10; }
    }
    private static final List<Stufe> STUFEN = List.of(
            new Stufe(3, "Lesestarter", "🌱"),
            new Stufe(5, "Leseentdecker", "📖"),
            new Stufe(10, "Bücherfreund", "📚"),
            new Stufe(20, "Lesefieber", "🔥"),
            new Stufe(50, "Leseprofi", "🥉"),
            new Stufe(100, "Lesemeister", "🥈"),
            new Stufe(150, "Büchermeister", "🥇"),
            new Stufe(200, "Lesestar", "⭐"),
            new Stufe(250, "Bücherstar", "🌟"),
            new Stufe(300, "Lesediamant", "💎"),
            new Stufe(350, "Bücherwächter", "🛡️"),
            new Stufe(400, "Lesekrieger", "⚔️"),
            new Stufe(450, "Bücherchampion", "🏅"),
            new Stufe(500, "Lesechampion", "🏆"),
            new Stufe(550, "Bücherweise", "🦉"),
            new Stufe(600, "Leseadler", "🦅"),
            new Stufe(650, "Bücherkönig", "👑"),
            new Stufe(700, "Leseherrscher", "🔱"),
            new Stufe(750, "Büchendrache", "🐉"),
            new Stufe(800, "Lesemagier", "🔮"),
            new Stufe(850, "Lesephönix", "☀️"),
            new Stufe(900, "Bücheruniversum", "🌌"),
            new Stufe(950, "Lesetitan", "💫"),
            new Stufe(1000, "Leselegende", "👑"));
    // Definiert die Meilensteine für die insgesamt gelesenen Seiten.
    public record SeitenStufe(int seiten, String name, String symbol) {}

    private static final List<SeitenStufe> SEITEN_STUFEN = List.of(
            new SeitenStufe(5, "starter", "🌱"),
            new SeitenStufe(10, "entdecker", "🔍"),
            new SeitenStufe(20, "freund", "📖"),
            new SeitenStufe(50, "fuchs", "🦊"),
            new SeitenStufe(100, "kenner", "🧭"),
            new SeitenStufe(300, "profi", "🥉"),
            new SeitenStufe(500, "meister", "🥈"),
            new SeitenStufe(750, "star", "⭐"),
            new SeitenStufe(1000, "sammler", "📚"),
            new SeitenStufe(1500, "champion", "🥇"),
            new SeitenStufe(3000, "held", "🏆"),
            new SeitenStufe(5000, "magier", "🔮"),
            new SeitenStufe(7500, "könig", "👑"),
            new SeitenStufe(10000, "legende", "🌌"));

    // Enthält die Seitenzahl und die dazugehörigen Abzeichenstufen.
    public record SeitenAbzeichen(long geleseneSeiten, List<SeitenStufe> stufen) {
        // Prüft, ob die erforderliche Seitenzahl erreicht wurde.
        public boolean istFreigeschaltet(SeitenStufe stufe) {
            return geleseneSeiten >= stufe.seiten();
        }

        // Zählt die aktuell freigeschalteten Abzeichen.
        public long anzahlFreigeschaltet() {
            return stufen.stream().filter(this::istFreigeschaltet).count();
        }

        // Ermittelt die nächste noch nicht erreichte Stufe.
        public SeitenStufe naechsteStufe() {
            return stufen.stream().filter(stufe -> !istFreigeschaltet(stufe)).findFirst().orElse(null);
        }
    }

    // Berechnet die Seiten-Abzeichen ohne zusätzliche Einträge in der Datenbank.
    @Transactional(readOnly = true)
    public SeitenAbzeichen berechneSeitenAbzeichen(Long id) {
        pruefeEigenenBenutzer(id);
        long seiten = tagebuchRepository.summiereGeleseneSeiten(id, LocalDate.now());
        return new SeitenAbzeichen(seiten, SEITEN_STUFEN);
    }

    // Prüft den Zugriff auf persönliche Leseserie-Daten.
    private void pruefeEigenenBenutzer(Long id) {
        if (authenticatedUser.get().filter(u -> u.getId().equals(id)).isEmpty())
            throw new org.springframework.security.access.AccessDeniedException("Kein Zugriff.");
    }
    // Enthält die aktuelle und längste Leseserie sowie die Lesetage.
    public record Leseserie(int aktuell, int laengste, Set<LocalDate> lesetage, Stufe naechste) {}
    // Berechnet die Serien über alle bisherigen Lesetage.
    @Transactional(readOnly = true)
    public Leseserie berechneLeseserie(Long id) {
        pruefeEigenenBenutzer(id);
        return berechneLeseserie(id, findeErhalteneStufen(id));
    }

    // Lädt die bereits vergebenen Meilensteine.
    private Set<Integer> findeErhalteneStufen(Long id) {
        return Set.copyOf(serieRepository.findeErhalteneStufen(id));
    }

    // Berechnet die Leseserie mit den bereits geladenen Meilensteinen.
    private Leseserie berechneLeseserie(Long id, Set<Integer> erhalten) {
        LocalDate heute = LocalDate.now();
        Set<LocalDate> tage = Set.copyOf(tagebuchRepository.findeLesetage(id, heute));
        int laengste = 0, laufend = 0;
        LocalDate vorher = null;
        for (LocalDate tag : tage.stream().sorted().toList()) {
            laufend = vorher != null && vorher.plusDays(1).equals(tag) ? laufend + 1 : 1;
            laengste = Math.max(laengste, laufend);
            vorher = tag;
        }
        int aktuell = vorher != null && !vorher.isBefore(heute.minusDays(1)) ? laufend : 0;
        Stufe naechste = STUFEN.stream().filter(stufe -> !erhalten.contains(stufe.tage())).findFirst().orElse(null);
        return new Leseserie(aktuell, laengste, Set.copyOf(tage), naechste);
    }
    // Vergibt bisher nicht erhaltene Meilensteine anhand der gesamten Lesehistorie.
    @Transactional
    public void pruefeLeseserie(Long id) {
        pruefeEigenenBenutzer(id);
        Set<Integer> erhalten = findeErhalteneStufen(id);
        if (STUFEN.stream().allMatch(stufe -> erhalten.contains(stufe.tage()))) return;
        Leseserie serie = berechneLeseserie(id, erhalten);
        for (Stufe stufe : STUFEN) {
            if (serie.laengste() >= stufe.tage() && !erhalten.contains(stufe.tage()))
                serieRepository.vergebe(id, stufe.tage(), stufe.punkte(), stufe.name(), LocalDate.now());
        }
    }
    // Vereinheitlicht die Anzeige beider Belohnungsarten mit einem eindeutigen Navigationsschlüssel.
    public record BelohnungsAnzeige(String name, long punkte, LocalDate datum, boolean leseserie, int tage,
                                    String schluessel, String challengeTitel) {
        public BelohnungsAnzeige(String name, long punkte, LocalDate datum, boolean leseserie, int tage) {
            this(name, punkte, datum, leseserie, tage, leseserie ? "serie-" + tage : "", null);
        }

        // Liefert den sichtbaren Namen auch bei reinen Punktebelohnungen.
        public String anzeigename() {
            return name == null || name.isBlank() ? "Punktebelohnung" : name;
        }
    }

    // Lädt beide Belohnungsarten für den gesamten Erfolgsverlauf.
    @Transactional(readOnly = true)
    public List<BelohnungsAnzeige> findeAlleAnzeigen(Long id) {
        pruefeEigenenBenutzer(id);
        return erstelleAnzeigen(belohnungRepository.findeMitChallenge(id), serieRepository.findByBenutzerId(id));
    }

    // Lädt beide Belohnungsarten für einen Kalenderzeitraum ohne Abfragen pro Tag.
    @Transactional(readOnly = true)
    public List<BelohnungsAnzeige> findeAnzeigenImZeitraum(Long id, LocalDate start, LocalDate ende) {
        pruefeEigenenBenutzer(id);
        if (start == null || ende == null || ende.isBefore(start)) {
            throw new IllegalArgumentException("Bitte einen gültigen Zeitraum angeben.");
        }
        return erstelleAnzeigen(belohnungRepository.findByBenutzerIdAndVergebenAmBetween(id, start, ende),
                serieRepository.findByBenutzerIdAndVergebenAmBetween(id, start, ende));
    }

    // Lädt die vergebenen Punkte und das Vergabedatum der sichtbaren abgeschlossenen Challenges.
    @Transactional(readOnly = true)
    public List<BelohnungsAnzeige> findeChallengeAnzeigen(Long id, List<Long> challengeIds) {
        pruefeEigenenBenutzer(id);
        if (challengeIds.isEmpty()) return List.of();
        return erstelleAnzeigen(belohnungRepository.findeMitChallengeIds(id, challengeIds), List.of());
    }

    // Sortiert die Belohnungen auch bei gleichem Vergabedatum eindeutig.
    private List<BelohnungsAnzeige> erstelleAnzeigen(List<ChallengeBelohnung> challenges,
                                                     List<LeseserieBelohnung> serien) {
        List<BelohnungsAnzeige> liste = new ArrayList<>();
        for (ChallengeBelohnung b : challenges)
            liste.add(new BelohnungsAnzeige(b.getAbzeichenName(), b.getPunkte() == null ? 0 : b.getPunkte(),
                    b.getVergebenAm(), false, 0, "challenge-" + b.getLesechallenge().getId(), b.getLesechallenge().getTitel()));
        for (LeseserieBelohnung b : serien)
            liste.add(new BelohnungsAnzeige(b.getAbzeichenName(), b.getPunkte(), b.getVergebenAm(), true,
                    b.getTage(), "serie-" + b.getTage(), null));
        return liste.stream().sorted(Comparator.comparing(BelohnungsAnzeige::datum).reversed()
                .thenComparing(BelohnungsAnzeige::schluessel)).toList();
    }

    // Liefert das Symbol einer tatsächlich erhaltenen Belohnung.
    public String belohnungsSymbol(BelohnungsAnzeige belohnung) {
        if (belohnung.leseserie()) {
            return STUFEN.stream().filter(s -> s.tage() == belohnung.tage())
                    .map(Stufe::symbol).findFirst().orElse("🏅");
        }
        return switch (belohnung.anzeigename()) {
            case "Leseroutine" -> "📚";
            case "Monatsheld" -> "💎";
            case "Lesekönig" -> "👑";
            default -> "🏅";
        };
    }
    // Filtert die Anzeigen nach dem gewählten Zeitraum.
    public List<BelohnungsAnzeige> filtereAnzeigen(List<BelohnungsAnzeige> liste, Integer jahr, YearMonth monat, LocalDate tag) {
        return liste.stream().filter(b -> jahr == null || b.datum().getYear() == jahr)
                .filter(b -> monat == null || YearMonth.from(b.datum()).equals(monat))
                .filter(b -> tag == null || tag.equals(b.datum())).toList();
    }
    // Summiert die Punkte beider Belohnungsarten.
    public long summiereAnzeigen(List<BelohnungsAnzeige> liste) { return liste.stream().mapToLong(BelohnungsAnzeige::punkte).sum(); }
    // Zählt die Abzeichen beider Belohnungsarten.
    public long zaehleAnzeigen(List<BelohnungsAnzeige> liste) { return liste.stream().filter(b -> b.name() != null && !b.name().isBlank()).count(); }
    // Gibt alle verfügbaren Stufen zurück.
    public List<Stufe> findeStufen() { return STUFEN; }
}
