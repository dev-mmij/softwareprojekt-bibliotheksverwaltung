package com.softwareprojekt.gruppe8.marktplatz.views;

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
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.notification.Notification;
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
@Menu(title = "Buch verkaufen", order = 310)
@PermitAll 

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

        zustandAuswahl.setLabel("Zustand");
        zustandAuswahl.setItems(Angebot.zustand.values());

        Button speichern = new Button("Angebot erstellen", event -> speichern());
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        add(new H2("Buch verkaufen"), buchAuswahl, preisFeld, zustandAuswahl, beschreibungFeld, speichern);
    }

    private void speichern() {
        User verkaeufer = authenticatedUser.get().orElse(null);
        if (verkaeufer == null) {
            Notification.show("Fehler: Bitte zuerst einloggen");
            return;
        }
        

        try {
            marktplatzService.angebotErstellen(verkaeufer, buchAuswahl.getValue(), preisFeld.getValue(), beschreibungFeld.getValue(), zustandAuswahl.getValue());
            Notification.show("Angebot erfolgreich erstellt.");
            getUI().ifPresent(ui -> ui.navigate("marktplatz"));
        } catch (IllegalStateException fehler) {
            Notification.show(fehler.getMessage());
        }
    }
}
