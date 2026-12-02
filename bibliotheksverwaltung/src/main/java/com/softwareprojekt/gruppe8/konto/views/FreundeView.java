package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.Freundschaftsanfrage;
import com.softwareprojekt.gruppe8.konto.entity.Nachricht;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.konto.service.NachrichtService;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.Component;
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
    private User ausgewaehlterFreund;

    private TextField emailFeld;
    private TextField nachrichtFeld;

    private VerticalLayout anfragenListe;
    private VerticalLayout personenListe;
    private VerticalLayout nachrichtenListe;

    private Span freundAnzahl;
    private Span chatTitel;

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

        Button alle = new Button("Alle");
        Button online = new Button("Online");

        HorizontalLayout tabs = new HorizontalLayout(alle, online);
        tabs.setSpacing(false);

        personenListe = new VerticalLayout();
        personenListe.setPadding(false);
        personenListe.setSpacing(false);
        personenListe.setWidthFull();

        VerticalLayout liste = new VerticalLayout(
                kopf,
                suche,
                tabs,
                personenListe
        );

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

        HorizontalLayout kopf = new HorizontalLayout(chatTitel);
        kopf.setWidthFull();
        kopf.setAlignItems(Alignment.CENTER);

        nachrichtenListe = new VerticalLayout();
        nachrichtenListe.setPadding(false);
        nachrichtenListe.setSpacing(true);
        nachrichtenListe.setWidthFull();

        Div leererChat = new Div();
        leererChat.setText("Wähle einen Freund aus, um Nachrichten anzuzeigen.");
        leererChat.getStyle()
                .set("color", sekundaer)
                .set("text-align", "center")
                .set("padding", "80px 20px")
                .set("width", "100%")
                .set("box-sizing", "border-box");

        nachrichtenListe.add(leererChat);

        nachrichtFeld = new TextField();
        nachrichtFeld.setPlaceholder("Nachricht schreiben ...");
        nachrichtFeld.setWidthFull();
        nachrichtFeld.setEnabled(false);

        Button senden = new Button("Senden");
        senden.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        senden.getStyle().set("background", burgunder);
        senden.setEnabled(false);
        senden.addClickListener(event -> sendeNachricht());

        nachrichtFeld.addKeyPressListener(
                com.vaadin.flow.component.Key.ENTER,
                event -> sendeNachricht()
        );

        HorizontalLayout eingabe = new HorizontalLayout(nachrichtFeld, senden);
        eingabe.setWidthFull();
        eingabe.setFlexGrow(1, nachrichtFeld);

        VerticalLayout chat = new VerticalLayout(
                kopf,
                nachrichtenListe,
                eingabe
        );

        chat.setPadding(true);
        chat.setSpacing(true);
        chat.setWidthFull();
        chat.setMinHeight("400px");
        chat.setFlexGrow(1, nachrichtenListe);
        chat.getStyle()
                .set("background", flaeche)
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "16px")
                .set("box-sizing", "border-box");

        // Der Button wird über das Eingabefeld aktiviert, sobald ein Freund ausgewählt ist.
        nachrichtFeld.addValueChangeListener(event -> {
            // Die Sendemethode prüft zusätzlich, ob ein Freund ausgewählt wurde.
        });

        // Referenz für den Senden-Button am Eingabefeld speichern.
        nachrichtFeld.getElement().setProperty("sendButtonEnabled", false);

        return chat;
    }

    private void ladeDaten() {
        try {
            aktuellerUser = ladeAngemeldetenBenutzer();
            ladeAnfragen();
            ladeFreunde();
        } catch (RuntimeException e) {
            Notification.show("Daten konnten nicht geladen werden: " + e.getMessage());
        }
    }

    private void ladeAnfragen() {
        List<Freundschaftsanfrage> anfragen =
                freundschaftService.findeEingehendeAnfragen(aktuellerUser);

        anfragenListe.removeAll();

        if (anfragen.isEmpty()) {
            Span leererZustand = new Span("Keine neuen Freundschaftsanfragen.");
            leererZustand.getStyle()
                    .set("color", sekundaer)
                    .set("padding", "16px");
            anfragenListe.add(leererZustand);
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

        Span information = new Span("Möchte sich mit dir verbinden");
        information.getStyle()
                .set("display", "block")
                .set("font-size", "0.8rem")
                .set("color", sekundaer);

        VerticalLayout daten = new VerticalLayout(name, information);
        daten.setPadding(false);
        daten.setSpacing(false);

        Button annehmen = new Button("Annehmen");
        annehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        annehmen.getStyle().set("background", burgunder);
        annehmen.addClickListener(event -> {
            try {
                freundschaftService.akzeptiereAnfrage(
                        anfrage.getId(),
                        aktuellerUser
                );
                Notification.show("Freundschaftsanfrage angenommen.");
                ladeDaten();
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht angenommen werden: " + e.getMessage()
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
                Notification.show("Freundschaftsanfrage abgelehnt.");
                ladeAnfragen();
            } catch (RuntimeException e) {
                Notification.show(
                        "Anfrage konnte nicht abgelehnt werden: " + e.getMessage()
                );
            }
        });

        HorizontalLayout aktionen = new HorizontalLayout(annehmen, ablehnen);
        aktionen.setAlignItems(Alignment.CENTER);

        HorizontalLayout inhalt = new HorizontalLayout(daten, aktionen);
        inhalt.setWidthFull();
        inhalt.setJustifyContentMode(JustifyContentMode.BETWEEN);
        inhalt.setAlignItems(Alignment.CENTER);

        Div karte = erstelleKarte();
        karte.add(inhalt);
        return karte;
    }

    private void ladeFreunde() {
        List<Freundschaft> freundschaften =
                freundschaftService.findeFreunde(aktuellerUser);

        personenListe.removeAll();

        int anzahl = freundschaften.size();
        freundAnzahl.setText(anzahl + (anzahl == 1 ? " Freund" : " Freunde"));

        if (freundschaften.isEmpty()) {
            Span leererZustand = new Span("Noch keine Freunde vorhanden.");
            leererZustand.getStyle()
                    .set("color", sekundaer)
                    .set("padding", "20px 8px")
                    .set("text-align", "center");
            personenListe.add(leererZustand);
            return;
        }

        for (Freundschaft freundschaft : freundschaften) {
            User freund = freundschaft.getNutzer1().equals(aktuellerUser)
                    ? freundschaft.getNutzer2()
                    : freundschaft.getNutzer1();

            personenListe.add(erstelleFreund(freund));
        }
    }

    private Component erstelleFreund(User freund) {
        String name = ermittleAnzeigename(freund);
        String kuerzel = name.isBlank()
                ? "?"
                : name.substring(0, 1).toUpperCase();

        Span kuerzelSpan = new Span(kuerzel);
        kuerzelSpan.getStyle()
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

        Span nameSpan = new Span(name);
        nameSpan.getStyle().set("font-weight", "600");

        Span statusSpan = new Span("Freund");
        statusSpan.getStyle()
                .set("display", "block")
                .set("font-size", "0.75rem")
                .set("color", sekundaer);

        VerticalLayout daten = new VerticalLayout(nameSpan, statusSpan);
        daten.setPadding(false);
        daten.setSpacing(false);

        HorizontalLayout zeile = new HorizontalLayout(kuerzelSpan, daten);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.setSpacing(true);

        Div eintrag = new Div(zeile);
        eintrag.setWidthFull();
        eintrag.getStyle()
                .set("padding", "12px 8px")
                .set("border-bottom", "1px solid " + rahmen)
                .set("cursor", "pointer");

        eintrag.addClickListener(event -> waehleFreund(freund));

        return eintrag;
    }

    private void waehleFreund(User freund) {
        ausgewaehlterFreund = freund;
        chatTitel.setText(ermittleAnzeigename(freund));
        nachrichtFeld.setEnabled(true);
        ladeUnterhaltung();
    }

    private void ladeUnterhaltung() {
        if (aktuellerUser == null || ausgewaehlterFreund == null) {
            return;
        }

        List<Nachricht> nachrichten =
                nachrichtService.findeUnterhaltung(aktuellerUser, ausgewaehlterFreund);

        nachrichtenListe.removeAll();

        if (nachrichten.isEmpty()) {
            Span leererChat = new Span("Noch keine Nachrichten. Schreib zuerst!");
            leererChat.getStyle()
                    .set("color", sekundaer)
                    .set("text-align", "center")
                    .set("padding", "40px 20px");
            nachrichtenListe.add(leererChat);
            return;
        }

        for (Nachricht nachricht : nachrichten) {
            boolean eigeneNachricht =
                    nachricht.getAbsender().equals(aktuellerUser);

            Span nachrichtText = new Span(nachricht.getInhalt());
            nachrichtText.getStyle()
                    .set("padding", "10px 12px")
                    .set("border-radius", "10px")
                    .set("max-width", "70%")
                    .set("overflow-wrap", "anywhere")
                    .set("background", eigeneNachricht ? "#F1E3E0" : "#F5EEE5")
                    .set("align-self", eigeneNachricht ? "flex-end" : "flex-start");

            nachrichtenListe.add(nachrichtText);
        }
    }

    private void sendeNachricht() {
        if (ausgewaehlterFreund == null) {
            Notification.show("Wähle zuerst einen Freund aus.");
            return;
        }

        String inhalt = nachrichtFeld.getValue();
        if (inhalt == null || inhalt.isBlank()) {
            Notification.show("Bitte gib eine Nachricht ein.");
            return;
        }

        try {
            nachrichtService.sende(aktuellerUser, ausgewaehlterFreund, inhalt);
            nachrichtFeld.clear();
            ladeUnterhaltung();
        } catch (RuntimeException e) {
            Notification.show("Nachricht konnte nicht gesendet werden: " + e.getMessage());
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

    private String ermittleAnzeigename(User user) {
        if (user.getProfil() != null
                && user.getProfil().getAnzeigename() != null
                && !user.getProfil().getAnzeigename().isBlank()) {
            return user.getProfil().getAnzeigename();
        }

        return user.getUsername() == null ? "Unbekannter Nutzer" : user.getUsername();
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