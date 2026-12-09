package com.softwareprojekt.gruppe8.marktplatz.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.entity.Kauf;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.tabs.TabSheet;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@PageTitle("Mein Marktplatz")
@Route(value = "marktplatz/mein-marktplatz", layout = MainLayout.class)
@Menu(title = "Mein Marktplatz", order = 320)
@PermitAll
public class MeinMarktplatzView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final User user;

    private final Grid<Angebot> angeboteGrid =
            new Grid<>(Angebot.class, false);
    private final Grid<Kauf> kauefeGrid =
            new Grid<>(Kauf.class, false);
    private final Grid<Kauf> verkaufeGrid =
            new Grid<>(Kauf.class, false);

    public MeinMarktplatzView(
            MarktplatzService marktplatzService,
            AuthenticatedUser authenticatedUser
    ) {
        this.marktplatzService = marktplatzService;
        this.user = authenticatedUser.get().orElse(null);

        setSizeFull();
        baueAngeboteTabelle();
        baueKaeufeTabelle();
        baueVerkaeufeTabelle();

        TabSheet reiter = new TabSheet();
        reiter.add("Meine Angebote", angeboteGrid);
        reiter.add("Meine Käufe", kauefeGrid);
        reiter.add("Meine Verkäufe", verkaufeGrid);
        reiter.setSizeFull();

        add(new H2("Mein Marktplatz"), reiter);
        ladeDaten();
    }

    private void baueAngeboteTabelle() {
        angeboteGrid.setSizeFull();
        angeboteGrid.addColumn(angebot -> angebot.getBuch().getTitel())
                .setHeader("Titel");
        angeboteGrid.addColumn(Angebot::getZustand)
                .setHeader("Zustand");
        angeboteGrid.addColumn(angebot -> angebot.getPreis() + " €")
                .setHeader("Preis");
        angeboteGrid.addColumn(Angebot::getStatus)
                .setHeader("Status");

        angeboteGrid.addComponentColumn(angebot -> {
            Button loeschenButton = new Button("Löschen", event -> {
                try {
                    marktplatzService.AngebotLöschen(user, angebot.getId());
                    Notification.show("Angebot gelöscht");
                    ladeDaten();
                } catch (IllegalStateException fehler) {
                    Notification.show(fehler.getMessage());
                }
            });

            loeschenButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
            loeschenButton.setEnabled(
                    angebot.getStatus() != Angebot.Status.Verkauft
            );
            return loeschenButton;
        });
    }

    private void baueKaeufeTabelle() {
        kauefeGrid.addColumn(kauf -> kauf.getAngebot().getBuch().getTitel())
                .setHeader("Titel");
        kauefeGrid.addColumn(kauf -> kauf.getEndpreis() + " €")
                .setHeader("Preis");
        kauefeGrid.addColumn(kauf ->
                        profilAnzeigename(kauf.getAngebot().getVerkaeufer()))
                .setHeader("Verkäufer");
        kauefeGrid.addColumn(kauf -> kauf.getZahlungsart())
                .setHeader("Zahlungsart");

        kauefeGrid.addComponentColumn(kauf -> {
            Button bewertenButton = new Button(
                    "Bewerten",
                    event -> oeffneBewertungDialog(kauf)
            );
            bewertenButton.setEnabled(!marktplatzService.hatBewertet(kauf));
            return bewertenButton;
        });
    }

    private void oeffneBewertungDialog(Kauf kauf) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Bewertung abgeben");

        Select<Integer> sterne = new Select<>();
        sterne.setLabel("Bewertung (1-5 Sterne)");
        sterne.setItems(1, 2, 3, 4, 5);
        sterne.setItemLabelGenerator(zahl -> "★".repeat(zahl));

        TextArea kommentarFeld = new TextArea("Kommentar");
        dialog.add(new VerticalLayout(sterne, kommentarFeld));

        Button abbrechenButton = new Button(
                "Abbrechen",
                event -> dialog.close()
        );
        Button speichernButton = new Button("Speichern", event -> {
            if (sterne.getValue() == null) {
                Notification.show("Bitte eine Bewertung auswählen.");
                return;
            }

            try {
                marktplatzService.bewertungErstellen(
                        user,
                        kauf.getId(),
                        sterne.getValue(),
                        kommentarFeld.getValue()
                );
                Notification.show("Danke für deine Bewertung!");
                dialog.close();
                ladeDaten();
            } catch (IllegalStateException fehler) {
                Notification.show(fehler.getMessage());
            }
        });
        speichernButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechenButton, speichernButton);
        dialog.open();
    }

    private void baueVerkaeufeTabelle() {
        verkaufeGrid.addColumn(kauf -> kauf.getAngebot().getBuch().getTitel())
                .setHeader("Titel");
        verkaufeGrid.addColumn(kauf -> kauf.getEndpreis() + " €")
                .setHeader("Preis");
        verkaufeGrid.addColumn(kauf ->
                        profilAnzeigename(kauf.getKaeufer()))
                .setHeader("Käufer");
        verkaufeGrid.addColumn(kauf -> kauf.getZahlungsart())
                .setHeader("Zahlungsart");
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
            Notification.show("Dein Benutzerkonto wurde nicht gefunden.");
            return;
        }

        angeboteGrid.setItems(marktplatzService.getMeineAngebote(user));
        kauefeGrid.setItems(marktplatzService.getMeineKaeufe(user));
        verkaufeGrid.setItems(marktplatzService.getMeineVerkaeufe(user));
    }
}