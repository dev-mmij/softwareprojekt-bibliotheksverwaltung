package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.konto.service.NachrichtAnzeige;
import com.softwareprojekt.gruppe8.konto.service.NachrichtService;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

@Route(value = "freunde", layout = MainLayout.class)
@Menu(title = "Freunde", order = 510)
@PermitAll
public class FreundeView extends VerticalLayout {

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text)";
    private final String sekundaer = "var(--readly-text-sekundaer)";
    private final String flaeche = "var(--readly-flaeche)";
    private final String rahmen = "var(--readly-rahmen)";

    private final UserService userService;
    private final FreundschaftService freundschaftService;
    private final NachrichtService nachrichtService;

    private User aktuellerUser;
    private Long ausgewaehlterFreundId;

    private TextField emailFeld;
    private TextField nachrichtFeld;
    private VerticalLayout anfragenListe;
    private VerticalLayout personenListe;
    private VerticalLayout nachrichtenListe;
    private Span freundAnzahl;
    private Span chatTitel;
    private Button sendenButton;

    private List<FreundAnzeige> alleFreunde = List.of();

    public FreundeView(
            UserService userService,
            FreundschaftService freundschaftService,
            NachrichtService nachrichtService
    ) {
        this.userService = userService;
        this.freundschaftService = freundschaftService;
        this.nachrichtService = nachrichtService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);

        getStyle()
                .set("max-width", "1200px")
                .set("margin", "0 auto")
                .set("box-sizing", "border-box");

        add(
                erstelleKopfbereich(),
                erstelleAnfragen(),
                erstelleHauptbereich()
        );

        ladeDaten();
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Freunde");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", text)
                .set("margin", "0");

        Paragraph beschreibung = new Paragraph(
                "Verbinde dich mit anderen und tausche dich über Bücher aus."
        );
        beschreibung.getStyle()
                .set("color", sekundaer)
                .set("margin", "0");

        VerticalLayout ueberschrift = new VerticalLayout(titel, beschreibung);
        ueberschrift.setPadding(false);
        ueberschrift.setSpacing(false);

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

        anfragenListe = new VerticalLayout();
        anfragenListe.setPadding(false);
        anfragenListe.setSpacing(true);
        anfragenListe.setWidthFull();

        VerticalLayout bereich = new VerticalLayout(titel, anfragenListe);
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
        suche.addValueChangeListener(event ->
                zeigeFreunde(event.getValue())
        );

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

        sendenButton = new Button("Senden");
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
                chatTitel,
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
        List<Freundschaftsanfrage> anfragen =
                freundschaftService.findeEingehendeAnfragen(aktuellerUser);

        anfragenListe.removeAll();

        if (anfragen.isEmpty()) {
            Span leer = new Span("Keine neuen Freundschaftsanfragen.");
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

    private Component erstelleAnfrageKarte(Freundschaftsanfrage anfrage) {
        String absenderName = anfrage.getAbsender() == null
                ? "Unbekannter Nutzer"
                : anfrage.getAbsender().getUsername();

        Span name = new Span(absenderName);
        name.getStyle().set("font-weight", "600");

        Button annehmen = new Button("Annehmen", event -> {
            try {
                freundschaftService.akzeptiereAnfrage(
                        anfrage.getId(),
                        aktuellerUser
                );
                ladeDaten();
                Notification.show("Freundschaftsanfrage angenommen.");
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht angenommen werden: " + e.getMessage()
                );
            }
        });
        annehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        annehmen.getStyle().set("background", burgunder);

        Button ablehnen = new Button("Ablehnen", event -> {
            try {
                freundschaftService.lehneAnfrageAb(
                        anfrage.getId(),
                        aktuellerUser
                );
                ladeAnfragen();
                Notification.show("Freundschaftsanfrage abgelehnt.");
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht abgelehnt werden: " + e.getMessage()
                );
            }
        });

        VerticalLayout daten = new VerticalLayout(name);
        daten.setPadding(false);
        daten.setSpacing(false);

        HorizontalLayout aktionen = new HorizontalLayout(annehmen, ablehnen);
        HorizontalLayout inhalt = new HorizontalLayout(daten, aktionen);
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
                : suchtext.trim().toLowerCase();

        List<FreundAnzeige> passendeFreunde = alleFreunde.stream()
                .filter(freund -> {
                    String username = freund.username() == null
                            ? ""
                            : freund.username().toLowerCase();

                    String anzeigename = freund.anzeigename() == null
                            ? ""
                            : freund.anzeigename().toLowerCase();

                    return username.contains(filter)
                            || anzeigename.contains(filter);
                })
                .toList();

        if (passendeFreunde.isEmpty()) {
            String meldung = filter.isEmpty()
                    ? "Noch keine Freunde vorhanden."
                    : "Keine passenden Freunde gefunden.";

            Span leer = new Span(meldung);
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
                : freund.username();

        if (name == null || name.isBlank()) {
            name = "Unbekannter Nutzer";
        }

        final String nameFuerAnzeige = name;

        Span avatar = new Span(
                nameFuerAnzeige.substring(0, 1).toUpperCase()
        );
        avatar.getStyle()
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

        Span nameSpan = new Span(nameFuerAnzeige);
        nameSpan.getStyle().set("font-weight", "600");

        Span status = new Span("Freund");
        status.getStyle()
                .set("font-size", "0.75rem")
                .set("color", sekundaer);

        VerticalLayout daten = new VerticalLayout(nameSpan, status);
        daten.setPadding(false);
        daten.setSpacing(false);

        HorizontalLayout zeile = new HorizontalLayout(avatar, daten);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);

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
            ladeUnterhaltung();
        });

        return eintrag;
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
                for (NachrichtAnzeige nachricht : nachrichten) {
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

                    nachrichtenListe.add(inhalt);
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
                .findeMitProfilNachUsername(authentication.getName())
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