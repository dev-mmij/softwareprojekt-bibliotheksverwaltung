package com.softwareprojekt.gruppe8.marktplatz.views;

import org.vaadin.lineawesome.LineAwesomeIconUrl;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.formlayout.FormLayout;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.BigDecimalField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

@PageTitle ("Buch verkaufen")
@Route(value = "marktplatz/buch-verkaufen", layout = MainLayout.class)
@Menu(title = "Buch verkaufen", order = 310, icon = LineAwesomeIconUrl.HAND_HOLDING_USD_SOLID)
@PermitAll 
@StyleSheet ("styles/marktplatz/marktplatz.css")

public class BuchVerkaufenView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final AuthenticatedUser authenticatedUser;

    private final ComboBox<Buch> buchAuswahl = new ComboBox<>("Buch");
    private final BigDecimalField preisFeld = new BigDecimalField("Preis in €");
    private final Select<Angebot.zustand> zustandAuswahl = new Select<>();
    private final TextArea beschreibungFeld = new TextArea("Beschreibung");

    public BuchVerkaufenView(BuchService buchService, MarktplatzService marktplatzService, AuthenticatedUser authenticatedUser) {
        this.marktplatzService = marktplatzService;
        this.authenticatedUser = authenticatedUser;

        buchAuswahl.setItems(buchService.findAllBuecher());
        buchAuswahl.setItemLabelGenerator(buch -> buch.getTitel());

        zustandAuswahl.setItems(Angebot.zustand.values());
        zustandAuswahl.setLabel("Zustand");
        zustandAuswahl.setItemLabelGenerator(z -> z.toString().replace("WieNeu", "Wie neu").replace("SehrGut", "Sehr gut"));

        Button speichern = new Button("Angebot erstellen", event -> speichern());
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout container = erstelleContainer();

        H1 titel = new H1("Buch verkaufen");
        titel.addClassName("marktplatz-titel");
        Paragraph untertitel = new Paragraph("Stelle ein Buch ein.");
        untertitel.addClassName("marktplatz-untertitel");

        FormLayout formular = new FormLayout();
        formular.setResponsiveSteps(
                new FormLayout.ResponsiveStep("0",1),
                new FormLayout.ResponsiveStep("600px", 2));
        formular.add(buchAuswahl,2);
        formular.add(preisFeld,zustandAuswahl);
        formular.add(beschreibungFeld,2);
        formular.addClassName("marktplatz-karte");

        beschreibungFeld.setMinHeight("150px");
        beschreibungFeld.setMaxLength(255);

        Div kopf = new Div(titel, untertitel);
        kopf.addClassName("marktplatz-kopf");
        addComponentAtIndex(0, kopf);
        container.add(formular, speichern);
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

    private void speichern() {
        User verkaeufer = authenticatedUser.get().orElse(null);
        if (verkaeufer == null) {
            Notification.show("Fehler: Bitte zuerst einloggen").addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }
        

        try {
            marktplatzService.angebotErstellen(verkaeufer, buchAuswahl.getValue(), preisFeld.getValue(), beschreibungFeld.getValue(), zustandAuswahl.getValue());
            Notification.show("Angebot erfolgreich erstellt.").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            getUI().ifPresent(ui -> ui.navigate("marktplatz"));
        } catch (IllegalStateException fehler) {
            Notification.show(fehler.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}
