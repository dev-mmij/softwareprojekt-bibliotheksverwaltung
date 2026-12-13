package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.entity.records.AnfrageAnzeige;
import com.softwareprojekt.gruppe8.konto.service.BlockierungService;
import com.softwareprojekt.gruppe8.konto.entity.records.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.konto.entity.records.NachrichtAnzeige;
import com.softwareprojekt.gruppe8.konto.service.NachrichtService;
import com.softwareprojekt.gruppe8.konto.service.StummschaltungService;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

@Route(value = "freunde", layout = MainLayout.class)
@Menu(title = "Freunde", order = 510, icon = LineAwesomeIconUrl.USER_FRIENDS_SOLID)
@PermitAll
@StyleSheet("context://styles/konto/freunde.css")
public class FreundeView extends VerticalLayout {

    /** Primaerfarbe fuer das Avatar-SVG; muss als String vorliegen. */
    private static final String PRIMAER = "#7A2E3A";

    private static final DateTimeFormatter ZEIT_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private static final DateTimeFormatter TAG_FORMAT =
            DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN);

    private static final DateTimeFormatter FREUND_SEIT_FORMAT =
            DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN);

    private final UserService userService;
    private final FreundschaftService freundschaftService;
    private final NachrichtService nachrichtService;
    private final BlockierungService blockierungService;
    private final StummschaltungService stummschaltungService;
    private final UserRepository userRepository;

    private User aktuellerUser;
    private Long ausgewaehlterFreundId;
    private boolean zeigeGesendeteAnfragen;

    private TextField emailFeld;
    private TextField nachrichtFeld;

    private VerticalLayout anfragenListe;
    private VerticalLayout personenListe;
    private VerticalLayout nachrichtenListe;

    private Span freundAnzahl;
    private Span chatTitel;

    private Button empfangenButton;
    private Button gesendetButton;
    private Button sendenButton;
    private Button profilAnsehenButton;
    private Button stummschaltenButton;
    private Button blockierenButton;
    private Button freundEntfernenButton;

    private List<FreundAnzeige> alleFreunde = List.of();
    private List<AnfrageAnzeige> alleAnfragen = List.of();

    public FreundeView(
            UserService userService,
            FreundschaftService freundschaftService,
            NachrichtService nachrichtService,
            BlockierungService blockierungService,
            StummschaltungService stummschaltungService,
            UserRepository userRepository
    ) {
        this.userService = userService;
        this.freundschaftService = freundschaftService;
        this.nachrichtService = nachrichtService;
        this.blockierungService = blockierungService;
        this.stummschaltungService = stummschaltungService;
        this.userRepository = userRepository;

        addClassName("freunde-view");
        setWidthFull();
        setPadding(false);
        setSpacing(true);

        add(
                erstelleKopfbereich(),
                erstelleInhalt()
        );
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);

        // Erst hier laden: der Elementbaum steht, und die Abfragen laufen
        // einmal statt bei jedem Aufbau.
        if (aktuellerUser == null) {
            ladeDaten();
        }
    }

    /**
     * Fasst Anfragen und den Hauptbereich in einem eigenen, zentrierten Block
     * zusammen. Die Überschrift bleibt davon unberührt und beginnt links.
     *
     * @return zentrierter Inhaltsbereich
     */
    private Component erstelleInhalt() {
        VerticalLayout inhalt = new VerticalLayout(
                erstelleAnfragen(),
                erstelleHauptbereich()
        );
        inhalt.addClassName("inhalt");
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);
        return inhalt;
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Freunde");
        titel.addClassName("seitentitel");

        Paragraph beschreibung = new Paragraph(
                "Verbinde dich mit anderen und tausche dich über Bücher aus."
        );
        beschreibung.addClassName("seitenuntertitel");

        VerticalLayout ueberschrift = new VerticalLayout(titel, beschreibung);
        ueberschrift.addClassName("ueberschrift");
        ueberschrift.setWidthFull();
        ueberschrift.setPadding(false);
        ueberschrift.setSpacing(false);
        ueberschrift.setAlignItems(Alignment.START);

        emailFeld = new TextField("Freunde per E-Mail einladen");
        emailFeld.setPlaceholder("E-Mail-Adresse");
        emailFeld.setWidth("230px");

        Button einladen = new Button("Einladen");
        einladen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        einladen.addClassName("button-primaer");
        einladen.addClickListener(event ->
                sendeFreundschaftsanfrage(emailFeld.getValue())
        );

        HorizontalLayout einladung = new HorizontalLayout(emailFeld, einladen);
        einladung.setAlignItems(Alignment.END);

        HorizontalLayout kopf = new HorizontalLayout(ueberschrift, einladung);
        kopf.setWidthFull();
        kopf.setJustifyContentMode(JustifyContentMode.BETWEEN);
        kopf.setAlignItems(Alignment.START);

        return kopf;
    }

    private Component erstelleAnfragen() {
        H3 titel = new H3("Freundschaftsanfragen");
        titel.addClassName("abschnitt-titel");

        empfangenButton = new Button("Empfangen", event -> {
            zeigeGesendeteAnfragen = false;
            ladeAnfragen();
        });

        gesendetButton = new Button("Gesendet", event -> {
            zeigeGesendeteAnfragen = true;
            ladeAnfragen();
        });

        HorizontalLayout umschalter =
                new HorizontalLayout(empfangenButton, gesendetButton);
        umschalter.setSpacing(true);

        anfragenListe = new VerticalLayout();
        anfragenListe.setPadding(false);
        anfragenListe.setSpacing(true);
        anfragenListe.setWidthFull();

        VerticalLayout bereich =
                new VerticalLayout(titel, umschalter, anfragenListe);
        bereich.setPadding(false);
        bereich.setSpacing(true);
        bereich.setWidthFull();

        return bereich;
    }

    private Component erstelleHauptbereich() {
        VerticalLayout freundeliste = erstelleFreundeliste();
        VerticalLayout chat = erstelleChat();

        HorizontalLayout bereich = new HorizontalLayout(freundeliste, chat);
        bereich.setWidthFull();
        bereich.setAlignItems(Alignment.STRETCH);
        bereich.setFlexGrow(0, freundeliste);
        bereich.setFlexGrow(1, chat);

        return bereich;
    }

    private VerticalLayout erstelleFreundeliste() {
        H3 titel = new H3("Meine Freunde");
        titel.addClassName("abschnitt-titel");

        freundAnzahl = new Span("0 Freunde");
        freundAnzahl.addClassName("anzahl-text");

        HorizontalLayout kopf = new HorizontalLayout(titel, freundAnzahl);
        kopf.setWidthFull();
        kopf.setJustifyContentMode(JustifyContentMode.BETWEEN);
        kopf.setAlignItems(Alignment.BASELINE);

        TextField suche = new TextField();
        suche.setPlaceholder("Freunde suchen");
        suche.setWidthFull();
        suche.setClearButtonVisible(true);
        suche.addValueChangeListener(event -> zeigeFreunde(event.getValue()));

        personenListe = new VerticalLayout();
        personenListe.setPadding(false);
        personenListe.setSpacing(false);
        personenListe.setWidthFull();

        VerticalLayout liste = new VerticalLayout(kopf, suche, personenListe);
        liste.addClassName("freundeliste");
        liste.setPadding(true);
        liste.setSpacing(true);
        liste.setWidth("280px");
        liste.setMinWidth("280px");

        return liste;
    }

    private VerticalLayout erstelleChat() {
        chatTitel = new Span("Nachrichten");
        chatTitel.addClassName("chat-titel");

        HorizontalLayout chatKopf = new HorizontalLayout(chatTitel);
        chatKopf.setWidthFull();
        chatKopf.setAlignItems(Alignment.CENTER);

        profilAnsehenButton =
                new Button("Profil ansehen", VaadinIcon.USER.create());
        stummschaltenButton =
                new Button("Stummschalten", VaadinIcon.VOLUME_OFF.create());
        blockierenButton =
                new Button("Blockieren", VaadinIcon.BAN.create());
        freundEntfernenButton =
                new Button("Entfernen", VaadinIcon.USER.create());

        profilAnsehenButton.setEnabled(false);
        stummschaltenButton.setEnabled(false);
        blockierenButton.setEnabled(false);
        freundEntfernenButton.setEnabled(false);

        profilAnsehenButton.addClickListener(event -> zeigeFreundesprofil());
        stummschaltenButton.addClickListener(event ->
                schalteStummschaltungUm()
        );
        blockierenButton.addClickListener(event -> schalteBlockierungUm());
        freundEntfernenButton.addClickListener(event ->
                bestaetigeFreundEntfernen()
        );

        HorizontalLayout chatAktionen = new HorizontalLayout(
                profilAnsehenButton,
                stummschaltenButton,
                blockierenButton,
                freundEntfernenButton
        );
        chatAktionen.addClassName("chat-aktionen");
        chatAktionen.setWidthFull();
        chatAktionen.setAlignItems(Alignment.CENTER);

        nachrichtenListe = new VerticalLayout();
        nachrichtenListe.addClassName("nachrichtenliste");
        nachrichtenListe.setPadding(true);
        nachrichtenListe.setSpacing(true);
        nachrichtenListe.setWidthFull();
        nachrichtenListe.setMinHeight("0");

        Span platzhalter = new Span(
                "Wähle einen Freund aus, um Nachrichten anzuzeigen."
        );
        platzhalter.addClassName("chat-platzhalter");
        nachrichtenListe.add(platzhalter);

        nachrichtFeld = new TextField();
        nachrichtFeld.setPlaceholder("Nachricht schreiben ...");
        nachrichtFeld.setWidthFull();
        nachrichtFeld.setEnabled(false);

        sendenButton = new Button("Senden", VaadinIcon.PAPERPLANE.create());
        sendenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        sendenButton.addClassName("button-primaer");
        sendenButton.setEnabled(false);
        sendenButton.addClickListener(event -> sendeNachricht());

        nachrichtFeld.addKeyPressListener(Key.ENTER, event -> sendeNachricht());

        HorizontalLayout eingabe = new HorizontalLayout(nachrichtFeld, sendenButton);
        eingabe.setWidthFull();
        eingabe.setFlexGrow(1, nachrichtFeld);
        eingabe.setAlignItems(Alignment.END);

        VerticalLayout chat = new VerticalLayout(
                chatKopf,
                chatAktionen,
                nachrichtenListe,
                eingabe
        );
        chat.addClassName("chat");
        chat.setPadding(true);
        chat.setSpacing(true);
        chat.setWidthFull();
        chat.setMinWidth("0");
        chat.setHeight("70vh");
        chat.setMinHeight("400px");
        chat.setFlexGrow(1, nachrichtenListe);

        return chat;
    }

    private void ladeDaten() {
        try {
            aktuellerUser = ladeAngemeldetenBenutzer();
            ladeAnfragen();
            ladeFreunde();
        } catch (RuntimeException e) {
            Notification.show(
                    "Daten konnten nicht geladen werden: " + e.getMessage()
            );
        }
    }

    private void ladeAnfragen() {
        if (aktuellerUser == null) {
            return;
        }

        try {
            alleAnfragen = freundschaftService.findeAnfragenFuerAnzeige(
                    aktuellerUser,
                    zeigeGesendeteAnfragen
            );

            aktualisiereAnfrageUmschalter();

            anfragenListe.removeAll();

            if (alleAnfragen.isEmpty()) {
                Span leer = new Span(zeigeGesendeteAnfragen
                        ? "Keine offenen gesendeten Anfragen."
                        : "Keine neuen Freundschaftsanfragen.");
                leer.addClassName("leer-hinweis");
                anfragenListe.add(leer);
                return;
            }

            // Alle Karten in einem Rutsch: ein Tree-Changes-Paket statt eines
            // Rundlaufs pro Karte.
            List<Component> karten = alleAnfragen.stream()
                    .map(this::erstelleAnfrageKarte)
                    .map(Component.class::cast)
                    .toList();

            anfragenListe.add(karten.toArray(Component[]::new));
        } catch (RuntimeException e) {
            Notification.show(
                    "Anfragen konnten nicht geladen werden: " + e.getMessage()
            );
        }
    }

    /**
     * Zaehlt nur noch, statt beide Anfragelisten zu laden: fuer die
     * Beschriftung wurden vorher zwei vollstaendige Abfragen ausgefuehrt.
     */
    private void aktualisiereAnfrageUmschalter() {
        if (aktuellerUser == null
                || empfangenButton == null
                || gesendetButton == null) {
            return;
        }

        long empfangeneAnzahl =
                freundschaftService.zaehleOffeneAnfragen(aktuellerUser, false);
        long gesendeteAnzahl =
                freundschaftService.zaehleOffeneAnfragen(aktuellerUser, true);

        empfangenButton.setText("Empfangen (" + empfangeneAnzahl + ")");
        gesendetButton.setText("Gesendet (" + gesendeteAnzahl + ")");

        empfangenButton.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
        gesendetButton.removeThemeVariants(ButtonVariant.LUMO_PRIMARY);
        empfangenButton.removeThemeVariants(ButtonVariant.LUMO_TERTIARY);
        gesendetButton.removeThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button aktiveSchaltflaeche =
                zeigeGesendeteAnfragen ? gesendetButton : empfangenButton;
        Button inaktiveSchaltflaeche =
                zeigeGesendeteAnfragen ? empfangenButton : gesendetButton;

        aktiveSchaltflaeche.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        aktiveSchaltflaeche.addClassName("button-primaer");

        inaktiveSchaltflaeche.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        inaktiveSchaltflaeche.removeClassName("button-primaer");
    }

    /**
     * Baut die Karte aus dem fertigen Anzeigeobjekt. Der frueher hier
     * stehende Zugriff auf anfrage.getAbsender().getProfil() ist entfallen;
     * ohne offene Session brach er mit "Could not initialize proxy" ab.
     */
    private Component erstelleAnfrageKarte(AnfrageAnzeige anfrage) {
        Span name = new Span(anfrage.anzeigename());
        name.addClassName("anfrage-name");

        HorizontalLayout inhalt = new HorizontalLayout(name);
        inhalt.setWidthFull();
        inhalt.setJustifyContentMode(JustifyContentMode.BETWEEN);
        inhalt.setAlignItems(Alignment.CENTER);

        if (anfrage.ausgehend()) {
            Span status = new Span("Ausstehend");
            status.addClassName("anfrage-status");

            Button zurueckziehen = new Button("Zur\u00fcckziehen");
            zurueckziehen.addClassName("button-gefahr");
            zurueckziehen.addClickListener(event ->
                    bestaetigeAnfrageZurueckziehen(anfrage.id())
            );

            HorizontalLayout aktionen = new HorizontalLayout(zurueckziehen);
            aktionen.setSpacing(true);
            aktionen.setPadding(false);

            inhalt.add(status, aktionen);
        } else {
            Button ablehnen = new Button("Ablehnen");
            ablehnen.addClassName("button-gefahr");
            ablehnen.addClickListener(event ->
                    bestaetigeAnfrageAblehnen(anfrage.id())
            );

            Button annehmen = new Button("Annehmen");
            annehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            annehmen.addClassName("button-primaer");
            annehmen.addClickListener(event -> nehmeAnfrageAn(anfrage.id()));

            HorizontalLayout aktionen =
                    new HorizontalLayout(ablehnen, annehmen);
            aktionen.setSpacing(true);
            aktionen.setPadding(false);

            inhalt.add(aktionen);
        }

        Div karte = erstelleKarte();
        karte.add(inhalt);

        return karte;
    }

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.addClassName("anfrage-karte");
        karte.setWidthFull();
        return karte;
    }

    private void nehmeAnfrageAn(Long anfrageId) {
        try {
            freundschaftService.akzeptiereAnfrage(anfrageId, aktuellerUser);
            Notification.show("Freundschaftsanfrage angenommen.");
            ladeAnfragen();
            ladeFreunde();
        } catch (RuntimeException e) {
            Notification.show(
                    "Anfrage konnte nicht angenommen werden: " + e.getMessage()
            );
        }
    }

    private void bestaetigeAnfrageZurueckziehen(Long anfrageId) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Anfrage zur\u00fcckziehen");
        dialog.setText("M\u00f6chtest du diese Anfrage wirklich zur\u00fcckziehen?");
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.setConfirmText("Zur\u00fcckziehen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                freundschaftService.zieheAnfrageZurueck(
                        anfrageId, aktuellerUser
                );
                Notification.show("Anfrage zur\u00fcckgezogen.");
                ladeAnfragen();
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht zur\u00fcckgezogen werden: "
                                + e.getMessage()
                );
            }
        });
        dialog.open();
    }

    private void bestaetigeAnfrageAblehnen(Long anfrageId) {
        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Anfrage ablehnen");
        dialog.setText("M\u00f6chtest du diese Anfrage wirklich ablehnen?");
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.setConfirmText("Ablehnen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> {
            try {
                freundschaftService.lehneAnfrageAb(anfrageId, aktuellerUser);
                Notification.show("Anfrage abgelehnt.");
                ladeAnfragen();
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht abgelehnt werden: "
                                + e.getMessage()
                );
            }
        });
        dialog.open();
    }

    private void zeigeFreunde(String suchtext) {
        if (personenListe == null) {
            return;
        }

        personenListe.removeAll();

        if (alleFreunde.isEmpty()) {
            Span leer = new Span("Noch keine Freunde vorhanden.");
            leer.addClassName("liste-hinweis");
            personenListe.add(leer);
            return;
        }

        String filter = suchtext == null
                ? ""
                : suchtext.trim().toLowerCase(Locale.ROOT);

        List<FreundAnzeige> passendeFreunde = alleFreunde.stream()
                .filter(freund -> {
                    String anzeigename = freund.anzeigename() == null
                            ? ""
                            : freund.anzeigename().toLowerCase(Locale.ROOT);

                    return anzeigename.contains(filter);
                })
                .toList();

        if (passendeFreunde.isEmpty()) {
            Span leer = new Span(filter.isEmpty()
                    ? "Noch keine Freunde vorhanden."
                    : "Keine passenden Freunde gefunden.");
            leer.addClassName("liste-hinweis");
            personenListe.add(leer);
            return;
        }

        for (FreundAnzeige freund : passendeFreunde) {
            personenListe.add(erstelleFreund(freund));
        }
    }

    private Component erstelleFreund(FreundAnzeige freund) {
        String name = freund.anzeigename() != null
                && !freund.anzeigename().isBlank()
                ? freund.anzeigename()
                : "Unbekannter Nutzer";

        final String nameFuerAnzeige = name;

        Component avatar;
        byte[] profilbild = freund.profilbild();

        if (profilbild != null && profilbild.length > 0) {
            String bildBase64 = Base64.getEncoder().encodeToString(profilbild);

            Image bild = new Image(
                    "data:image/png;base64," + bildBase64,
                    "Profilbild von " + nameFuerAnzeige
            );
            bild.setWidth("40px");
            bild.setHeight("40px");
            bild.addClassName("avatar-bild");
            avatar = bild;
        } else {
            Span kuerzel = new Span(
                    nameFuerAnzeige.substring(0, 1).toUpperCase(Locale.ROOT)
            );
            kuerzel.addClassName("avatar-kuerzel");
            avatar = kuerzel;
        }

        Span nameSpan = new Span(nameFuerAnzeige);
        nameSpan.addClassName("name-text");

        String seitText = freund.befreundetSeit() == null
                ? "Freund"
                : "Mit dir befreundet seit "
                + freund.befreundetSeit().format(
                FREUND_SEIT_FORMAT
        );

        Span seitSpan = new Span(seitText);
        seitSpan.addClassName("seit-text");

        VerticalLayout daten = new VerticalLayout(nameSpan, seitSpan);
        daten.setPadding(false);
        daten.setSpacing(false);

        HorizontalLayout zeile = new HorizontalLayout(avatar, daten);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.setSpacing(true);

        Span badge = null;

        long ungelesen = freund.ungeleseneNachrichten();
        if (!freund.stummgeschaltet() && ungelesen > 0) {
            badge = new Span(
                    ungelesen > 99 ? "99+" : String.valueOf(ungelesen)
            );
            badge.addClassName("ungelesen-badge");
            zeile.add(badge);
        }

        // Der Klick-Handler ist eine Lambda und darf nur effectively final
        // Variablen lesen. badge wird oben erst zugewiesen, deshalb hier eine
        // unveraenderliche Kopie fuer die Lambda.
        final Span badgeFuerKlick = badge;

        Div eintrag = new Div(zeile);
        eintrag.addClassName("freund-eintrag");
        eintrag.setWidthFull();

        eintrag.addClickListener(event -> {
            ausgewaehlterFreundId = freund.userId();
            chatTitel.setText(nameFuerAnzeige);

            nachrichtFeld.setEnabled(true);
            sendenButton.setEnabled(true);
            profilAnsehenButton.setEnabled(true);
            stummschaltenButton.setEnabled(true);
            blockierenButton.setEnabled(true);
            freundEntfernenButton.setEnabled(true);

            freundEntfernenButton.addClassName("button-gefahr");

            aktualisiereStummschaltButton();
            aktualisiereBlockierButton();

            try {
                nachrichtService.markiereAlsGelesen(
                        aktuellerUser.getId(),
                        ausgewaehlterFreundId
                );
            } catch (RuntimeException e) {
                Notification.show(
                        "Nachrichten konnten nicht als gelesen markiert werden: "
                                + e.getMessage()
                );
            }

            ladeUnterhaltung();

            // Nur der eigene Badge aendert sich. Die Liste komplett neu zu
            // bauen hiess vorher: eine Abfrage plus ein N+1 bei jedem Klick.
            if (badgeFuerKlick != null) {
                badgeFuerKlick.setVisible(false);
            }
        });

        return eintrag;
    }

    private void zeigeFreundesprofil() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        try {
            boolean istFreund = freundschaftService.findeFreunde(aktuellerUser)
                    .stream()
                    .anyMatch(freundschaft ->
                            (freundschaft.getNutzer1() != null
                                    && freundschaft.getNutzer1().getId()
                                    .equals(ausgewaehlterFreundId))
                                    || (freundschaft.getNutzer2() != null
                                    && freundschaft.getNutzer2().getId()
                                    .equals(ausgewaehlterFreundId))
                    );

            if (!istFreund) {
                Notification.show("Dieses Profil ist nicht verfügbar.");
                return;
            }

            User freund = userRepository.findById(ausgewaehlterFreundId)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Freund wurde nicht gefunden."
                            ));

            var profil = freund.getProfil();

            String anzeigename = profil == null
                    ? ""
                    : wertOderLeer(profil.getAnzeigename());

            String vorname = profil == null
                    ? ""
                    : wertOderLeer(profil.getVorname());

            String nachname = profil == null
                    ? ""
                    : wertOderLeer(profil.getNachname());

            String standort = profil == null
                    ? ""
                    : wertOderLeer(profil.getStandort());

            String bio = profil == null
                    ? ""
                    : wertOderLeer(profil.getKurzeBio());

            String titelName = !anzeigename.isBlank()
                    ? anzeigename
                    : "Nutzer";

            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Freundesprofil");
            dialog.setWidth("min(560px, 94vw)");
            dialog.setMaxWidth("560px");
            dialog.setCloseOnEsc(true);
            dialog.setCloseOnOutsideClick(true);

            VerticalLayout inhalt = new VerticalLayout();
            inhalt.addClassName("popup-inhalt");
            inhalt.setPadding(false);
            inhalt.setSpacing(true);
            inhalt.setWidthFull();

            Image profilbild = erstellePopupProfilbild(
                    profil == null ? null : profil.getProfilbild(),
                    vorname,
                    nachname,
                    titelName
            );

            H3 name = new H3(titelName);
            name.addClassName("popup-name");

            VerticalLayout kopfText = new VerticalLayout(name);
            kopfText.setPadding(false);
            kopfText.setSpacing(false);

            HorizontalLayout profilKopf = new HorizontalLayout(
                    profilbild,
                    kopfText
            );
            profilKopf.addClassName("popup-profilkopf");
            profilKopf.setWidthFull();
            profilKopf.setAlignItems(Alignment.CENTER);
            profilKopf.setSpacing(true);

            inhalt.add(profilKopf);

            if (profil == null) {
                Span keinProfil = new Span(
                        "Für diesen Nutzer sind noch keine Profilangaben vorhanden."
                );
                keinProfil.addClassName("liste-hinweis");
                inhalt.add(keinProfil);
            } else {
                String vollerName = (vorname + " " + nachname).trim();

                if (!vollerName.isBlank()) {
                    inhalt.add(erstelleProfilAbschnitt("Name", vollerName));
                }

                inhalt.add(erstelleProfilAbschnitt(
                        "Standort",
                        standort.isBlank() ? "Nicht angegeben" : standort
                ));

                inhalt.add(erstelleProfilAbschnitt(
                        "Über mich",
                        bio.isBlank() ? "Noch keine Bio hinterlegt." : bio
                ));
            }

            Button schliessen = new Button(
                    "Schließen",
                    event -> dialog.close()
            );
            schliessen.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            schliessen.addClassName("button-text");

            dialog.add(inhalt);
            dialog.getFooter().add(schliessen);
            dialog.open();

        } catch (RuntimeException e) {
            Notification.show(
                    "Freundesprofil konnte nicht geladen werden: " + e.getMessage()
            );
        }
    }

    private Image erstellePopupProfilbild(
            byte[] bildDaten,
            String vorname,
            String nachname,
            String anzeigename
    ) {
        Image bild = new Image();
        bild.setWidth("88px");
        bild.setHeight("88px");
        bild.addClassName("popup-bild");

        if (bildDaten != null && bildDaten.length > 0) {
            bild.setSrc(
                    "data:image/jpeg;base64,"
                            + Base64.getEncoder().encodeToString(bildDaten)
            );
            bild.setAlt("Profilbild von " + anzeigename);
        } else {
            String kuerzel = erstelleProfilKuerzel(vorname, nachname, anzeigename);
            bild.setSrc(erstelleProfilKuerzelSvg(kuerzel));
            bild.setAlt(
                    kuerzel.isBlank()
                            ? "Kein Profilbild"
                            : "Initialen " + kuerzel
            );
        }

        return bild;
    }

    private Component erstelleProfilAbschnitt(String titel, String wert) {
        H3 ueberschrift = new H3(titel);
        ueberschrift.addClassName("popup-abschnitt-titel");

        Paragraph abschnittText = new Paragraph(wert);
        abschnittText.addClassName("popup-abschnitt-text");

        VerticalLayout abschnitt =
                new VerticalLayout(ueberschrift, abschnittText);
        abschnitt.addClassName("popup-abschnitt");
        abschnitt.setPadding(false);
        abschnitt.setSpacing(false);
        abschnitt.setWidthFull();

        return abschnitt;
    }

    private String erstelleProfilKuerzel(
            String vorname,
            String nachname,
            String anzeigename
    ) {
        String erstes = vorname.isBlank() ? "" : vorname.substring(0, 1);
        String zweites = nachname.isBlank() ? "" : nachname.substring(0, 1);
        String kuerzel = (erstes + zweites).trim();

        if (kuerzel.isBlank() && anzeigename != null && !anzeigename.isBlank()) {
            kuerzel = anzeigename.substring(0, 1);
        }

        return kuerzel.toUpperCase(Locale.ROOT);
    }

    private String erstelleProfilKuerzelSvg(String kuerzel) {
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' "
                + "width='96' height='96' viewBox='0 0 96 96'>"
                + "<circle cx='48' cy='48' r='48' fill='#F1E3E0'/>"
                + "<text x='48' y='49' text-anchor='middle' "
                + "dominant-baseline='middle' font-family='Arial, sans-serif' "
                + "font-size='30' font-weight='600' fill='" + PRIMAER + "'>"
                + kuerzel
                + "</text></svg>";

        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(
                svg.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
    }

    private void aktualisiereStummschaltButton() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            return;
        }

        boolean stummgeschaltet = stummschaltungService.istStummgeschaltet(
                aktuellerUser.getId(),
                ausgewaehlterFreundId
        );

        stummschaltenButton.setText(
                stummgeschaltet
                        ? "Stummschaltung aufheben"
                        : "Stummschalten"
        );
    }

    private void schalteStummschaltungUm() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        try {
            boolean jetztStummgeschaltet =
                    stummschaltungService.umschalten(
                            aktuellerUser.getId(),
                            ausgewaehlterFreundId
                    );

            aktualisiereStummschaltButton();
            ladeFreunde();

            Notification.show(
                    jetztStummgeschaltet
                            ? "Nutzer wurde stummgeschaltet."
                            : "Stummschaltung wurde aufgehoben."
            );
        } catch (RuntimeException e) {
            Notification.show(
                    "Stummschaltung konnte nicht geändert werden: "
                            + e.getMessage()
            );
        }
    }

    private void aktualisiereBlockierButton() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            return;
        }

        boolean selbstBlockiert = blockierungService.hatSelbstBlockiert(
                aktuellerUser.getId(),
                ausgewaehlterFreundId
        );

        blockierenButton.setText(
                selbstBlockiert ? "Blockierung aufheben" : "Blockieren"
        );
    }

    private void schalteBlockierungUm() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        try {
            if (blockierungService.hatSelbstBlockiert(
                    aktuellerUser.getId(),
                    ausgewaehlterFreundId
            )) {
                blockierungService.blockierungAufheben(
                        aktuellerUser.getId(),
                        ausgewaehlterFreundId
                );
                Notification.show("Blockierung wurde aufgehoben.");
            } else {
                blockierungService.blockiere(
                        aktuellerUser.getId(),
                        ausgewaehlterFreundId
                );
                Notification.show(
                        "Nutzer wurde blockiert. Zwischen euch können keine Nachrichten mehr gesendet werden."
                );
            }

            aktualisiereBlockierButton();
        } catch (RuntimeException e) {
            Notification.show(
                    "Blockierung konnte nicht geändert werden: " + e.getMessage()
            );
        }
    }

    private void bestaetigeFreundEntfernen() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        ConfirmDialog dialog = new ConfirmDialog();
        dialog.setHeader("Freund entfernen?");
        dialog.setText(
                "Die Freundschaft wird beendet. Der bisherige Chatverlauf bleibt erhalten."
        );
        dialog.setCancelable(true);
        dialog.setCancelText("Abbrechen");
        dialog.setConfirmText("Entfernen");
        dialog.setConfirmButtonTheme("error primary");
        dialog.addConfirmListener(event -> entferneAusgewaehltenFreund());
        dialog.open();
    }

    private void entferneAusgewaehltenFreund() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        try {
            freundschaftService.entferneFreund(
                    aktuellerUser.getId(),
                    ausgewaehlterFreundId
            );

            ausgewaehlterFreundId = null;
            chatTitel.setText("Nachrichten");
            nachrichtFeld.clear();
            nachrichtFeld.setEnabled(false);
            sendenButton.setEnabled(false);
            profilAnsehenButton.setEnabled(false);
            stummschaltenButton.setEnabled(false);
            blockierenButton.setEnabled(false);
            freundEntfernenButton.setEnabled(false);

            freundEntfernenButton.removeClassName("button-gefahr");

            stummschaltenButton.setText("Stummschalten");
            blockierenButton.setText("Blockieren");

            nachrichtenListe.removeAll();

            Span platzhalter = new Span(
                    "Wähle einen Freund aus, um Nachrichten anzuzeigen."
            );
            platzhalter.addClassName("chat-platzhalter");
            nachrichtenListe.add(platzhalter);

            ladeFreunde();
            Notification.show("Freund wurde entfernt.");
        } catch (RuntimeException e) {
            Notification.show(
                    "Freund konnte nicht entfernt werden: " + e.getMessage()
            );
        }
    }

    private void ladeUnterhaltung() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            return;
        }

        try {
            List<NachrichtAnzeige> nachrichten =
                    nachrichtService.findeUnterhaltung(
                            aktuellerUser.getId(),
                            ausgewaehlterFreundId
                    );

            nachrichtenListe.removeAll();

            if (nachrichten.isEmpty()) {
                Span leer = new Span("Noch keine Nachrichten. Schreib zuerst!");
                leer.addClassName("chat-platzhalter");
                nachrichtenListe.add(leer);
            } else {
                LocalDate angezeigtesDatum = null;

                for (NachrichtAnzeige nachricht : nachrichten) {
                    LocalDate nachrichtenDatum = nachricht.gesendetAm() == null
                            ? null
                            : nachricht.gesendetAm().toLocalDate();

                    if (nachrichtenDatum != null
                            && !nachrichtenDatum.equals(angezeigtesDatum)) {
                        Span tagesUeberschrift = new Span(
                                formatiereTagesUeberschrift(nachrichtenDatum)
                        );
                        tagesUeberschrift.addClassName("tages-ueberschrift");

                        HorizontalLayout datumZeile =
                                new HorizontalLayout(tagesUeberschrift);
                        datumZeile.setWidthFull();
                        datumZeile.setJustifyContentMode(
                                JustifyContentMode.CENTER
                        );

                        nachrichtenListe.add(datumZeile);
                        angezeigtesDatum = nachrichtenDatum;
                    }

                    Span inhalt = new Span(nachricht.inhalt());
                    inhalt.addClassName("nachricht");
                    // Die Seite haengt am Absender und bleibt deshalb in Java.
                    inhalt.addClassName(
                            nachricht.eigeneNachricht()
                                    ? "nachricht-eigen"
                                    : "nachricht-fremd"
                    );

                    String zeitText = nachricht.gesendetAm() == null
                            ? ""
                            : nachricht.gesendetAm().format(
                            ZEIT_FORMAT
                    );

                    Span zeit = new Span(zeitText);
                    zeit.addClassName("nachricht-zeit");

                    VerticalLayout nachrichtenBlock =
                            new VerticalLayout(inhalt, zeit);
                    nachrichtenBlock.setPadding(false);
                    nachrichtenBlock.setSpacing(false);
                    nachrichtenBlock.setWidthFull();
                    nachrichtenBlock.setAlignItems(
                            nachricht.eigeneNachricht()
                                    ? Alignment.END
                                    : Alignment.START
                    );

                    nachrichtenListe.add(nachrichtenBlock);
                }
            }

            nachrichtenListe.getElement().executeJs(
                    "this.scrollTop = this.scrollHeight"
            );
        } catch (RuntimeException e) {
            Notification.show(
                    "Unterhaltung konnte nicht geladen werden: " + e.getMessage()
            );
        }
    }

    private String formatiereTagesUeberschrift(LocalDate datum) {
        LocalDate heute = LocalDate.now();

        if (datum.equals(heute)) {
            return "Heute";
        }
        if (datum.equals(heute.minusDays(1))) {
            return "Gestern";
        }

        return datum.format(TAG_FORMAT);
    }

    private void sendeNachricht() {
        if (aktuellerUser == null
                || ausgewaehlterFreundId == null
                || nachrichtFeld == null
                || nachrichtFeld.getValue().isBlank()) {
            return;
        }

        try {
            nachrichtService.sende(
                    aktuellerUser.getId(),
                    ausgewaehlterFreundId,
                    nachrichtFeld.getValue().trim()
            );
            nachrichtFeld.clear();
            ladeUnterhaltung();
        } catch (RuntimeException e) {
            Notification.show(
                    "Nachricht konnte nicht gesendet werden: " + e.getMessage()
            );
        }
    }

    private void sendeFreundschaftsanfrage(String email) {
        if (aktuellerUser == null) {
            return;
        }

        if (email == null || email.isBlank()) {
            Notification.show("Bitte gib eine E-Mail-Adresse ein.");
            return;
        }

        try {
            User empfaenger = userRepository
                    .findByEmailIgnoreCase(email.trim())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Es gibt keinen Nutzer mit dieser E-Mail-Adresse."
                    ));

            freundschaftService.sendeAnfrage(aktuellerUser, empfaenger);
            emailFeld.clear();
            ladeAnfragen();
            Notification.show("Freundschaftsanfrage wurde gesendet.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            Notification.show(e.getMessage());
        } catch (RuntimeException e) {
            Notification.show(
                    "Anfrage konnte nicht gesendet werden: " + e.getMessage()
            );
        }
    }

    private void ladeFreunde() {
        if (aktuellerUser == null) {
            return;
        }

        try {
            alleFreunde = freundschaftService
                    .findeFreundeFuerAnzeige(aktuellerUser);

            if (freundAnzahl != null) {
                freundAnzahl.setText(alleFreunde.size() + " Freunde");
            }

            zeigeFreunde("");
        } catch (RuntimeException e) {
            Notification.show(
                    "Freunde konnten nicht geladen werden: " + e.getMessage()
            );
        }
    }

    private User ladeAngemeldetenBenutzer() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("Du musst angemeldet sein.");
        }

        return userService
                .findeNachEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Angemeldeter Benutzer wurde nicht gefunden."
                        ));
    }

    private String wertOderLeer(String wert) {
        return wert == null ? "" : wert.trim();
    }
}
