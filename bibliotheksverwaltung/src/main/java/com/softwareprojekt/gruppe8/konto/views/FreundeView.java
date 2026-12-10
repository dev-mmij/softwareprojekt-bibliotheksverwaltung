package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.service.BlockierungService;
import com.softwareprojekt.gruppe8.konto.service.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.konto.service.NachrichtAnzeige;
import com.softwareprojekt.gruppe8.konto.service.NachrichtService;
import com.softwareprojekt.gruppe8.konto.service.StummschaltungService;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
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
public class FreundeView extends VerticalLayout {

    /** Breite des zentrierten Inhaltsbereichs unter der Überschrift. */
    private static final String INHALT_MAX_BREITE = "1200px";

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text)";
    private final String sekundaer = "var(--readly-text-sekundaer)";
    private final String flaeche = "var(--readly-flaeche)";
    private final String rahmen = "var(--readly-rahmen)";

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

        setWidthFull();
        setPadding(false);
        setSpacing(true);

        getStyle()
                .set("box-sizing", "border-box")
                .set("width", "100%")
                .set("max-width", "none")
                .set("margin", "0")
                .set("padding", "24px 24px 32px 24px");

        add(
                erstelleKopfbereich(),
                erstelleInhalt()
        );

        ladeDaten();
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
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);
        inhalt.getStyle()
                .set("box-sizing", "border-box")
                .set("max-width", INHALT_MAX_BREITE)
                .set("margin", "0 auto");
        return inhalt;
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Freunde");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", text)
                .set("margin", "0")
                .set("text-align", "left");

        Paragraph beschreibung = new Paragraph(
                "Verbinde dich mit anderen und tausche dich über Bücher aus."
        );
        beschreibung.getStyle()
                .set("color", sekundaer)
                .set("margin", "0")
                .set("text-align", "left");

        VerticalLayout ueberschrift = new VerticalLayout(titel, beschreibung);
        ueberschrift.setWidthFull();
        ueberschrift.setPadding(false);
        ueberschrift.setSpacing(false);
        ueberschrift.setAlignItems(Alignment.START);
        ueberschrift.getStyle().set("text-align", "left");

        emailFeld = new TextField("Freunde per E-Mail einladen");
        emailFeld.setPlaceholder("E-Mail-Adresse");
        emailFeld.setWidth("230px");

        Button einladen = new Button("Einladen");
        einladen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        einladen.getStyle().set("background", burgunder);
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
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("margin", "0");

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
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("margin", "0");

        freundAnzahl = new Span("0 Freunde");
        freundAnzahl.getStyle()
                .set("font-size", "0.8rem")
                .set("color", sekundaer);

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
        liste.setPadding(true);
        liste.setSpacing(true);
        liste.setWidth("280px");
        liste.setMinWidth("280px");
        liste.getStyle()
                .set("background", flaeche)
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "16px")
                .set("box-sizing", "border-box");

        return liste;
    }

    private VerticalLayout erstelleChat() {
        chatTitel = new Span("Nachrichten");
        chatTitel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.2rem")
                .set("font-weight", "600")
                .set("color", text);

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
        chatAktionen.setWidthFull();
        chatAktionen.setAlignItems(Alignment.CENTER);
        chatAktionen.getStyle()
                .set("border-bottom", "1px solid " + rahmen)
                .set("padding-bottom", "8px");

        nachrichtenListe = new VerticalLayout();
        nachrichtenListe.setPadding(true);
        nachrichtenListe.setSpacing(true);
        nachrichtenListe.setWidthFull();
        nachrichtenListe.setMinHeight("0");
        nachrichtenListe.getStyle()
                .set("overflow-y", "auto")
                .set("overflow-x", "hidden")
                .set("min-height", "0")
                .set("box-sizing", "border-box")
                .set("background", "#fffaf7")
                .set("border-radius", "10px");

        Span platzhalter = new Span(
                "Wähle einen Freund aus, um Nachrichten anzuzeigen."
        );
        platzhalter.getStyle()
                .set("color", sekundaer)
                .set("text-align", "center")
                .set("padding", "40px 20px");
        nachrichtenListe.add(platzhalter);

        nachrichtFeld = new TextField();
        nachrichtFeld.setPlaceholder("Nachricht schreiben ...");
        nachrichtFeld.setWidthFull();
        nachrichtFeld.setEnabled(false);

        sendenButton = new Button("Senden", VaadinIcon.PAPERPLANE.create());
        sendenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        sendenButton.getStyle()
                .set("background", burgunder)
                .set("color", "white")
                .set("font-weight", "600");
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
        chat.setPadding(true);
        chat.setSpacing(true);
        chat.setWidthFull();
        chat.setMinWidth("0");
        chat.setHeight("70vh");
        chat.setMinHeight("400px");
        chat.setFlexGrow(1, nachrichtenListe);
        chat.getStyle()
                .set("box-sizing", "border-box")
                .set("background", flaeche)
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "16px");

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

        List<Freundschaftsanfrage> anfragen = zeigeGesendeteAnfragen
                ? freundschaftService.findeAusgehendeAnfragen(aktuellerUser)
                : freundschaftService.findeEingehendeAnfragen(aktuellerUser);

        aktualisiereAnfrageUmschalter();
        anfragenListe.removeAll();

        if (anfragen.isEmpty()) {
            Span leer = new Span(zeigeGesendeteAnfragen
                    ? "Keine offenen gesendeten Anfragen."
                    : "Keine neuen Freundschaftsanfragen.");
            leer.getStyle()
                    .set("color", sekundaer)
                    .set("padding", "16px");
            anfragenListe.add(leer);
            return;
        }

        for (Freundschaftsanfrage anfrage : anfragen) {
            anfragenListe.add(erstelleAnfrageKarte(anfrage));
        }
    }

    private void aktualisiereAnfrageUmschalter() {
        if (aktuellerUser == null
                || empfangenButton == null
                || gesendetButton == null) {
            return;
        }

        int empfangeneAnzahl = freundschaftService
                .findeEingehendeAnfragen(aktuellerUser)
                .size();

        int gesendeteAnzahl = freundschaftService
                .findeAusgehendeAnfragen(aktuellerUser)
                .size();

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
        aktiveSchaltflaeche.getStyle()
                .set("background", burgunder)
                .set("color", "white");

        inaktiveSchaltflaeche.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        inaktiveSchaltflaeche.getStyle()
                .remove("background")
                .remove("color");
    }

    private Component erstelleAnfrageKarte(Freundschaftsanfrage anfrage) {
        User angezeigterUser = zeigeGesendeteAnfragen
                ? anfrage.getEmpfaenger()
                : anfrage.getAbsender();

        String anzeigename = angezeigterUser == null
                || angezeigterUser.getProfil() == null
                ? null
                : angezeigterUser.getProfil().getAnzeigename();

        String nameText = anzeigename == null || anzeigename.isBlank()
                ? "Unbekannter Nutzer"
                : anzeigename;

        Span name = new Span(nameText);
        name.getStyle().set("font-weight", "600");

        HorizontalLayout inhalt;

        if (zeigeGesendeteAnfragen) {
            Span status = new Span("Ausstehend");
            status.getStyle().set("color", sekundaer);
            inhalt = new HorizontalLayout(name, status);
        } else {
            Button annehmen = new Button("Annehmen");
            annehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            annehmen.getStyle().set("background", burgunder);
            annehmen.addClickListener(event -> {
                try {
                    freundschaftService.akzeptiereAnfrage(
                            anfrage.getId(),
                            aktuellerUser
                    );
                    ladeDaten();
                    Notification.show("Freundschaftsanfrage angenommen.");
                } catch (RuntimeException e) {
                    Notification.show(
                            "Anfrage konnte nicht angenommen werden: "
                                    + e.getMessage()
                    );
                }
            });

            Button ablehnen = new Button("Ablehnen");
            ablehnen.addClickListener(event -> {
                try {
                    freundschaftService.lehneAnfrageAb(
                            anfrage.getId(),
                            aktuellerUser
                    );
                    ladeAnfragen();
                    Notification.show("Freundschaftsanfrage abgelehnt.");
                } catch (RuntimeException e) {
                    Notification.show(
                            "Anfrage konnte nicht abgelehnt werden: "
                                    + e.getMessage()
                    );
                }
            });

            HorizontalLayout aktionen = new HorizontalLayout(annehmen, ablehnen);
            inhalt = new HorizontalLayout(name, aktionen);
        }

        inhalt.setWidthFull();
        inhalt.setJustifyContentMode(JustifyContentMode.BETWEEN);
        inhalt.setAlignItems(Alignment.CENTER);

        Div karte = erstelleKarte();
        karte.add(inhalt);
        return karte;
    }

    private void ladeFreunde() {
        alleFreunde =
                freundschaftService.findeFreundeFuerAnzeige(aktuellerUser);

        freundAnzahl.setText(
                alleFreunde.size()
                        + (alleFreunde.size() == 1 ? " Freund" : " Freunde")
        );

        zeigeFreunde("");
    }

    private void zeigeFreunde(String suchtext) {
        personenListe.removeAll();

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
            leer.getStyle()
                    .set("color", sekundaer)
                    .set("padding", "20px 8px");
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
            bild.getStyle()
                    .set("flex", "0 0 40px")
                    .set("object-fit", "cover")
                    .set("border-radius", "50%");
            avatar = bild;
        } else {
            Span kuerzel = new Span(
                    nameFuerAnzeige.substring(0, 1).toUpperCase(Locale.ROOT)
            );
            kuerzel.getStyle()
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("justify-content", "center")
                    .set("width", "40px")
                    .set("height", "40px")
                    .set("min-width", "40px")
                    .set("min-height", "40px")
                    .set("box-sizing", "border-box")
                    .set("flex", "0 0 40px")
                    .set("border-radius", "50%")
                    .set("background", "#F1E3E0")
                    .set("color", burgunder)
                    .set("font-size", "0.75rem");
            avatar = kuerzel;
        }

        Span nameSpan = new Span(nameFuerAnzeige);
        nameSpan.getStyle().set("font-weight", "600");

        String seitText = freund.befreundetSeit() == null
                ? "Freund"
                : "Mit dir befreundet seit "
                + freund.befreundetSeit().format(
                DateTimeFormatter.ofPattern("d. MMM yyyy", Locale.GERMAN)
        );

        Span seitSpan = new Span(seitText);
        seitSpan.getStyle()
                .set("font-size", "0.75rem")
                .set("color", sekundaer);

        VerticalLayout daten = new VerticalLayout(nameSpan, seitSpan);
        daten.setPadding(false);
        daten.setSpacing(false);

        HorizontalLayout zeile = new HorizontalLayout(avatar, daten);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.setSpacing(true);

        long ungelesen = freund.ungeleseneNachrichten();
        if (!freund.stummgeschaltet() && ungelesen > 0) {
            Span badge = new Span(
                    ungelesen > 99 ? "99+" : String.valueOf(ungelesen)
            );
            badge.getStyle()
                    .set("display", "flex")
                    .set("align-items", "center")
                    .set("justify-content", "center")
                    .set("min-width", "20px")
                    .set("height", "20px")
                    .set("padding", "0 6px")
                    .set("box-sizing", "border-box")
                    .set("border-radius", "999px")
                    .set("background", burgunder)
                    .set("color", "white")
                    .set("font-size", "0.7rem")
                    .set("font-weight", "600");
            zeile.add(badge);
        }

        Div eintrag = new Div(zeile);
        eintrag.setWidthFull();
        eintrag.getStyle()
                .set("padding", "12px 8px")
                .set("border-bottom", "1px solid " + rahmen)
                .set("cursor", "pointer");

        eintrag.addClickListener(event -> {
            ausgewaehlterFreundId = freund.userId();
            chatTitel.setText(nameFuerAnzeige);

            nachrichtFeld.setEnabled(true);
            sendenButton.setEnabled(true);
            profilAnsehenButton.setEnabled(true);
            stummschaltenButton.setEnabled(true);
            blockierenButton.setEnabled(true);
            freundEntfernenButton.setEnabled(true);

            freundEntfernenButton.getStyle()
                    .set("color", "#B42318")
                    .set("background", "transparent")
                    .set("font-weight", "500");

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
            ladeFreunde();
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
            inhalt.setPadding(false);
            inhalt.setSpacing(true);
            inhalt.setWidthFull();
            inhalt.getStyle()
                    .set("padding", "8px 4px 20px")
                    .set("box-sizing", "border-box");

            Image profilbild = erstellePopupProfilbild(
                    profil == null ? null : profil.getProfilbild(),
                    vorname,
                    nachname,
                    titelName
            );

            H3 name = new H3(titelName);
            name.getStyle()
                    .set("font-family", "var(--readly-schrift-ueberschrift)")
                    .set("font-size", "1.6rem")
                    .set("line-height", "1.2")
                    .set("color", text)
                    .set("margin", "0");

            VerticalLayout kopfText = new VerticalLayout(name);
            kopfText.setPadding(false);
            kopfText.setSpacing(false);

            HorizontalLayout profilKopf = new HorizontalLayout(
                    profilbild,
                    kopfText
            );
            profilKopf.setWidthFull();
            profilKopf.setAlignItems(Alignment.CENTER);
            profilKopf.setSpacing(true);
            profilKopf.getStyle()
                    .set("padding", "18px")
                    .set("background", "#F7F0E7")
                    .set("border", "1px solid " + rahmen)
                    .set("border-radius", "16px")
                    .set("box-sizing", "border-box");

            inhalt.add(profilKopf);

            if (profil == null) {
                Span keinProfil = new Span(
                        "Für diesen Nutzer sind noch keine Profilangaben vorhanden."
                );
                keinProfil.getStyle()
                        .set("color", sekundaer)
                        .set("padding", "12px 4px");
                inhalt.add(keinProfil);
            } else {
                String vollerName = (vorname + " " + nachname).trim();

                if (!vollerName.isBlank()) {
                    inhalt.add(erstellePopupProfilAbschnitt(
                            "Name",
                            vollerName
                    ));
                }

                inhalt.add(erstellePopupProfilAbschnitt(
                        "Standort",
                        standort.isBlank() ? "Nicht angegeben" : standort
                ));

                inhalt.add(erstellePopupProfilAbschnitt(
                        "Über mich",
                        bio.isBlank() ? "Noch keine Bio hinterlegt." : bio
                ));
            }

            Button schliessen = new Button(
                    "Schließen",
                    event -> dialog.close()
            );
            schliessen.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            schliessen.getStyle()
                    .set("color", burgunder)
                    .set("font-weight", "600");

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
        bild.getStyle()
                .set("width", "88px")
                .set("height", "88px")
                .set("min-width", "88px")
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("background", "#F1E3E0")
                .set("border", "3px solid white")
                .set("box-shadow", "0 2px 10px rgba(53, 44, 41, 0.12)");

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

    private Component erstellePopupProfilAbschnitt(String titel, String wert) {
        H3 ueberschrift = new H3(titel);
        ueberschrift.getStyle()
                .set("font-size", "0.95rem")
                .set("font-weight", "700")
                .set("color", text)
                .set("margin", "0");

        Paragraph inhalt = new Paragraph(wert);
        inhalt.getStyle()
                .set("font-size", "1rem")
                .set("line-height", "1.5")
                .set("color", sekundaer)
                .set("white-space", "pre-wrap")
                .set("overflow-wrap", "anywhere")
                .set("margin", "2px 0 0");

        VerticalLayout abschnitt = new VerticalLayout(ueberschrift, inhalt);
        abschnitt.setPadding(false);
        abschnitt.setSpacing(false);
        abschnitt.setWidthFull();
        abschnitt.getStyle()
                .set("padding", "14px 16px")
                .set("background", "#FFFCF8")
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "12px")
                .set("box-sizing", "border-box");

        return abschnitt;
    }

    private String erstelleProfilKuerzel(
            String vorname,
            String nachname,
            String anzeigename
    ) {
        String erstes = vorname.isBlank()
                ? ""
                : vorname.substring(0, 1);

        String zweites = nachname.isBlank()
                ? ""
                : nachname.substring(0, 1);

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
                + "font-size='30' font-weight='600' fill='#7A2E3A'>"
                + kuerzel
                + "</text></svg>";

        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(
                svg.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
    }

    private Component erstelleProfilAbschnitt(String titel, String wert) {
        H3 ueberschrift = new H3(titel);
        ueberschrift.getStyle()
                .set("font-size", "1rem")
                .set("margin", "0")
                .set("color", text);

        Paragraph abschnittText = new Paragraph(wert);
        abschnittText.getStyle()
                .set("margin", "0")
                .set("color", sekundaer)
                .set("white-space", "pre-wrap")
                .set("overflow-wrap", "anywhere");

        VerticalLayout abschnitt =
                new VerticalLayout(ueberschrift, abschnittText);
        abschnitt.setPadding(false);
        abschnitt.setSpacing(false);
        abschnitt.setWidthFull();

        return abschnitt;
    }

    private String wertOderLeer(String wert) {
        return wert == null ? "" : wert.trim();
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

            freundEntfernenButton.getStyle()
                    .remove("color")
                    .remove("background")
                    .remove("font-weight");

            stummschaltenButton.setText("Stummschalten");
            blockierenButton.setText("Blockieren");

            nachrichtenListe.removeAll();

            Span platzhalter = new Span(
                    "Wähle einen Freund aus, um Nachrichten anzuzeigen."
            );
            platzhalter.getStyle()
                    .set("color", sekundaer)
                    .set("text-align", "center")
                    .set("padding", "40px 20px");
            nachrichtenListe.add(platzhalter);

            ladeFreunde();
            Notification.show("Freund wurde entfernt.");
        } catch (RuntimeException e) {
            Notification.show(
                    "Freund konnte nicht entfernt werden: "
                            + e.getMessage()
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
                leer.getStyle()
                        .set("color", sekundaer)
                        .set("text-align", "center")
                        .set("padding", "40px 20px");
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
                        tagesUeberschrift.getStyle()
                                .set("font-size", "0.75rem")
                                .set("color", sekundaer)
                                .set("text-align", "center")
                                .set("padding", "8px 0");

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
                    inhalt.getStyle()
                            .set("padding", "10px 12px")
                            .set("border-radius", "10px")
                            .set("max-width", "70%")
                            .set("overflow-wrap", "anywhere")
                            .set("box-sizing", "border-box");

                    if (nachricht.eigeneNachricht()) {
                        inhalt.getStyle()
                                .set("align-self", "flex-end")
                                .set("background", burgunder)
                                .set("color", "white");
                    } else {
                        inhalt.getStyle()
                                .set("align-self", "flex-start")
                                .set("background", "#F1E3E0")
                                .set("color", "#352c29");
                    }

                    String zeitText = nachricht.gesendetAm() == null
                            ? ""
                            : nachricht.gesendetAm().format(
                            DateTimeFormatter.ofPattern("HH:mm")
                    );

                    Span zeit = new Span(zeitText);
                    zeit.getStyle()
                            .set("font-size", "0.7rem")
                            .set("color", sekundaer);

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

        return datum.format(
                DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN)
        );
    }

    private void sendeNachricht() {
        if (aktuellerUser == null || ausgewaehlterFreundId == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        String inhalt = nachrichtFeld.getValue();
        if (inhalt == null || inhalt.isBlank()) {
            Notification.show("Bitte gib eine Nachricht ein.");
            return;
        }

        try {
            nachrichtService.sende(
                    aktuellerUser.getId(),
                    ausgewaehlterFreundId,
                    inhalt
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
        if (email == null || email.isBlank()) {
            Notification.show("Bitte eine E-Mail-Adresse eingeben.");
            return;
        }

        try {
            User absender = ladeAngemeldetenBenutzer();

            User empfaenger = userService.findeNachEmail(email)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "Kein Nutzer mit dieser E-Mail-Adresse gefunden."
                            ));

            freundschaftService.sendeAnfrage(absender, empfaenger);
            emailFeld.clear();
            Notification.show("Freundschaftsanfrage wurde gesendet.");
            ladeAnfragen();
        } catch (IllegalArgumentException | IllegalStateException e) {
            Notification.show(e.getMessage());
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

    private Div erstelleKarte() {
        Div karte = new Div();
        karte.setWidthFull();
        karte.getStyle()
                .set("background", flaeche)
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "16px")
                .set("padding", "16px")
                .set("box-sizing", "border-box");
        return karte;
    }
}
