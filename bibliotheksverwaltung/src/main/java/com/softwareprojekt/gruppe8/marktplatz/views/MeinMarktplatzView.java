package com.softwareprojekt.gruppe8.marktplatz.views;

import java.util.List;

import org.vaadin.lineawesome.LineAwesomeIconUrl;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@PageTitle("Mein Marktplatz")
@Route(value = "marktplatz/mein-marktplatz", layout = MainLayout.class)
@Menu(title = "Mein Marktplatz", order = 320, icon = LineAwesomeIconUrl.SHOPPING_BAG_SOLID)
@PermitAll
@StyleSheet("styles/marktplatz/marktplatz.css")

public class MeinMarktplatzView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final User user;

    private final Div angeboteListe = new Div();
    private final Div kaeufeListe = new Div();
    private final Div verkaeufeListe = new Div();

    public MeinMarktplatzView(MarktplatzService marktplatzService, AuthenticatedUser authenticatedUser) {

        this.marktplatzService = marktplatzService;
        this.user = authenticatedUser.get().orElse(null);

        angeboteListe.addClassName("marktplatz-raster");
        kaeufeListe.addClassName("marktplatz-raster");
        verkaeufeListe.addClassName("marktplatz-raster");

        TabSheet reiter = new TabSheet();
        reiter.add("Meine Angebote", angeboteListe);
        reiter.add("Meine Käufe", kaeufeListe);
        reiter.add("Meine Verkäufe", verkaeufeListe);
        reiter.setWidthFull();

        VerticalLayout container = erstelleContainer();

        H1 titel = new H1("Mein Marktplatz");
        titel.addClassName("marktplatz-titel");
        Paragraph untertitel = new Paragraph("Deine Angebote und Käufe im Überblick");
        untertitel.addClassName("marktplatz-untertitel");

        Div kopf = new Div(titel, untertitel);
        kopf.addClassName("marktplatz-kopf");
        addComponentAtIndex(0, kopf);
        container.add(reiter);
        ladeDaten();
    }

    private VerticalLayout erstelleContainer() {
        setWidthFull();
        setPadding(false);
        addClassName("marktplatz-seite");

        VerticalLayout container = new VerticalLayout();
        container.addClassName("marktplatz-container");
        add(container);
        return container;
    }

    private Div erstelleAngebotKachel(Angebot angebot) {
        Div kachel = erstelleKachel(angebot.getBuch(), angebot.getPreis() + " €",
                angebot.getZustand().toString().replace("WieNeu", "Wie neu").replace("SehrGut", "Sehr gut") + " - " + angebot.getStatus());
        Button loescheButton = new Button("Löschen", event -> {
            try {
                marktplatzService.angebotLoeschen(user, angebot.getId());
                Notification.show("Angebot gelöscht").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                ladeDaten();
            } catch (IllegalStateException fehler) {
                Notification.show(fehler.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        loescheButton.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_SMALL);
        if (angebot.getStatus() == Angebot.Status.Verkauft) {
            loescheButton.setEnabled(false);
        }
        Button bearbeitenButton = new Button("Bearbeiten", event -> oeffneBearbeitenDialog(angebot));
        bearbeitenButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        bearbeitenButton.setEnabled(angebot.getStatus() != Angebot.Status.Verkauft);
        kachel.add(bearbeitenButton, loescheButton);
        return kachel;
    }

    private void oeffneBearbeitenDialog(Angebot angebot) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Angebot bearbeiten");

        BigDecimalField preisFeld = new BigDecimalField("Preis in €");
        preisFeld.setValue(angebot.getPreis());

        Select<Angebot.zustand> zustandFeld = new Select<>();
        zustandFeld.setLabel("Zustand");
        zustandFeld.setItems(Angebot.zustand.values());
        zustandFeld
                .setItemLabelGenerator(z -> z.toString().replace("WieNeu", "Wie neu").replace("SehrGut", "Sehr gut"));
        zustandFeld.setValue(angebot.getZustand());

        TextArea beschreibungsFeld = new TextArea("Beschreibung");
        beschreibungsFeld.setMaxLength(255);
        if (angebot.getBeschreibung() != null) {
            beschreibungsFeld.setValue(angebot.getBeschreibung());
        }

        dialog.add(new VerticalLayout(preisFeld, zustandFeld, beschreibungsFeld));

        Button abbrechenButton = new Button("Abbrechen", event -> dialog.close());
        Button speichernButton = new Button("Speichern", event -> {
            try {
                marktplatzService.angebotBearbeiten(user, angebot.getId(), preisFeld.getValue(),
                        beschreibungsFeld.getValue(), zustandFeld.getValue());
                Notification.show("Angebot gespeichert").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                ladeDaten();
            } catch (IllegalStateException fehler) {
                Notification.show(fehler.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        speichernButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechenButton, speichernButton);
        dialog.open();

    }

    private Div erstelleKaufKachel(Kauf kauf) {
        Div kachel = erstelleKachel(kauf.getAngebot().getBuch(), kauf.getEndpreis() + " €",
                "von " + profilAnzeigename(kauf.getAngebot().getVerkaeufer()));

        Button bewertenButton = new Button("Bewerten", event -> oeffneBewertungDialog(kauf));
        bewertenButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        if (marktplatzService.hatBewertet(kauf)) {
            bewertenButton.setText("Bewertet");
            bewertenButton.setEnabled(false);
        }
        kachel.add(bewertenButton);
        return kachel;
    }

    private void oeffneBewertungDialog(Kauf kauf) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Bewertung abgeben");

        Select<Integer> sterne = new Select<>();
        sterne.setLabel("Bewertung (1-5 Sterne)");
        sterne.setItems(1, 2, 3, 4, 5);
        sterne.setItemLabelGenerator(zahl -> "★".repeat(zahl));

        TextArea kommentarFeld = new TextArea("Kommentar");
        kommentarFeld.setMaxLength(255);

        dialog.add(new VerticalLayout(sterne, kommentarFeld));

        Button abbrechenButton = new Button(
                "Abbrechen",
                event -> dialog.close());
        Button speichernButton = new Button("Speichern", event -> {
            if (sterne.getValue() == null) {
                Notification.show("Bitte eine Bewertung auswählen.").addThemeVariants(NotificationVariant.LUMO_ERROR);
                return;
            }

            try {
                marktplatzService.bewertungErstellen(
                        user,
                        kauf.getId(),
                        sterne.getValue(),
                        kommentarFeld.getValue());
                Notification.show("Danke für deine Bewertung!").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                ladeDaten();
            } catch (IllegalStateException fehler) {
                Notification.show(fehler.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        speichernButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechenButton, speichernButton);
        dialog.open();
    }

    private Div erstelleVerkaufKachel(Kauf kauf) {
        return erstelleKachel(kauf.getAngebot().getBuch(), kauf.getEndpreis() + " €",
                "an " + profilAnzeigename(kauf.getKaeufer()) + " - "
                        + kauf.getZahlungsart().toString().replace("BarzahlungBeiAbholung", "Barzahlung bei Abholung"));
    }

    private Div erstelleKachel(Buch buch, String preisText, String infoText) {
        Image cover = new Image(buch.getCoverUrl(), "Cover");
        cover.addClassName("angebot-cover");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");

        Span titel = new Span(buch.getTitel());
        titel.addClassName("angebot-titel");

        Span preis = new Span(preisText);
        preis.addClassName("angebot-preis");

        Span info = new Span(infoText);
        info.addClassName("angebot-text");

        Div kachel = new Div(cover, titel, preis, info);
        kachel.addClassName("angebot");
        kachel.addClassName("ohne-klick");
        return kachel;

    }

    private String profilAnzeigename(User user) {
        if (user == null || user.getProfil() == null) {
            return "Unbekannter Nutzer";
        }

        String anzeigename = user.getProfil().getAnzeigename();

        return anzeigename == null || anzeigename.isBlank()
                ? "Unbekannter Nutzer"
                : anzeigename;
    }

    private void ladeDaten() {
        if (user == null) {
            Notification.show("Dein Benutzerkonto wurde nicht gefunden.")
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        angeboteListe.removeAll();
        List<Angebot> angebote = marktplatzService.getMeineAngebote(user);
        for (Angebot angebot : angebote) {
            angeboteListe.add(erstelleAngebotKachel(angebot));
        }
        if (angebote.isEmpty()) {
            angeboteListe.add(new Paragraph("Du hast noch keine Bücher angeboten."));
        }

        kaeufeListe.removeAll();
        List<Kauf> kaeufe = marktplatzService.getMeineKaeufe(user);
        for (Kauf kauf : kaeufe) {
            kaeufeListe.add(erstelleKaufKachel(kauf));
        }
        if (kaeufe.isEmpty()) {
            kaeufeListe.add(new Paragraph("Du hast noch nichts gekauft."));
        }

        verkaeufeListe.removeAll();
        List<Kauf> verkaeufe = marktplatzService.getMeineVerkaeufe(user);
        for (Kauf kauf : verkaeufe) {
            verkaeufeListe.add(erstelleVerkaufKachel(kauf));
        }
        if (verkaeufe.isEmpty()) {
            verkaeufeListe.add(new Paragraph("Du hast noch nichts verkauft."));
        }
    }
}