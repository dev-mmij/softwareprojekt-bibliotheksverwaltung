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
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;


@PageTitle ("Angebot")
@Route (value = "marktplatz/angebot/:id", layout = MainLayout.class)
@PermitAll 
public class AngebotDetailView extends VerticalLayout implements BeforeEnterObserver {

    private final MarktplatzService marktplatzService;
    private final AuthenticatedUser authenticatedUser;

    private Angebot angebot;

    public AngebotDetailView(MarktplatzService marktplatzService, AuthenticatedUser authenticatedUser) {
        this.marktplatzService = marktplatzService;
        this.authenticatedUser = authenticatedUser;
    }

    @Override

    public void beforeEnter(BeforeEnterEvent event) {
        Long angebotId = Long.valueOf(event.getRouteParameters().get("id").orElse("0"));
        angebot = marktplatzService.getAngebotById(angebotId);

        if (angebot == null) {
            Notification.show("Angebot nicht gefunden");
            event.forwardTo("marktplatz");
            return;
        }
        zeigeAngebot();
    }

    private void zeigeAngebot() {
        removeAll();
        Image cover = new Image(angebot.getBuch().getCoverUrl(), "Cover");
        cover.setHeight("200px");

        Button kaufenButton = new Button("Kaufen", event -> oeffneKaufDialog());
        kaufenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button zurueck = new Button("Zurück zum Marktplatz", event -> getUI().ifPresent(ui -> ui.navigate("marktplatz")));

        add(new H2(angebot.getBuch().getTitel()),cover,new Paragraph("Zustand: " + angebot.getZustand()),new Paragraph("Preis: " + angebot.getPreis() + " €"),new Paragraph("Beschreibung: " + angebot.getBeschreibung()),kaufenButton, zurueck);}

        private void oeffneKaufDialog() {
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Kauf abschließen");

            Paragraph text = new Paragraph("Möchten Sie das Buch '" + angebot.getBuch().getTitel() + "' für " + angebot.getPreis() + " € kaufen?");

            Select<Kauf.Zahlungsart> zahlungsartAuswahl = new Select<>();
            zahlungsartAuswahl.setLabel("Zahlungsart");
            zahlungsartAuswahl.setItems(Kauf.Zahlungsart.values());

            dialog.add(text, zahlungsartAuswahl);

            Button abbrechen = new Button("Abbrechen", event -> dialog.close());
            Button jetztKaufen = new Button("Jetzt kaufen", event -> kaufen(dialog, zahlungsartAuswahl.getValue()));
            jetztKaufen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            dialog.getFooter().add(abbrechen, jetztKaufen);
            dialog.open();}


    private void kaufen(Dialog dialog, Kauf.Zahlungsart zahlungsart) {
        User kaeufer = authenticatedUser.get().orElse(null);
        if (kaeufer == null) {
            Notification.show("Bitte zuerst einloggen");
            return;
        }

        try {
            marktplatzService.kaufen(kaeufer, angebot.getId(), zahlungsart);
            Notification.show("Kauf erfolgreich abgeschlossen.");
            dialog.close();
            getUI().ifPresent(ui -> ui.navigate("marktplatz"));
        } catch (IllegalStateException fehler) {
            Notification.show(fehler.getMessage());
        }
    }
    
}
