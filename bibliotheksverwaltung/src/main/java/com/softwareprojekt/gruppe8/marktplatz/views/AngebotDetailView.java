package com.softwareprojekt.gruppe8.marktplatz.views;

import java.time.format.DateTimeFormatter;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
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
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;


@PageTitle ("Angebot")
@Route (value = "marktplatz/angebot/:id([0-9]+)", layout = MainLayout.class)
@PermitAll 
@StyleSheet ("styles/marktplatz/marktplatz.css")
public class AngebotDetailView extends VerticalLayout implements BeforeEnterObserver {

    private final MarktplatzService marktplatzService;
    private final AuthenticatedUser authenticatedUser;

    private Angebot angebot;
    private final VerticalLayout container;

    public AngebotDetailView(MarktplatzService marktplatzService, AuthenticatedUser authenticatedUser) {
        this.marktplatzService = marktplatzService;
        this.authenticatedUser = authenticatedUser;
        container = erstelleContainer();

        H1 seitenTitel = new H1("Angebot");
        seitenTitel.addClassName("marktplatz-titel");
        Paragraph seitenText = new Paragraph("Details zum Buchangebot");
        seitenText.addClassName("marktplatz-untertitel");
        Div kopf = new Div(seitenTitel, seitenText);
        kopf.addClassName("marktplatz-kopf");
        addComponentAtIndex(0, kopf);
    }

    @Override

    public void beforeEnter(BeforeEnterEvent event) {
        Long angebotId = Long.valueOf(event.getRouteParameters().get("id").orElse("0"));
        angebot = marktplatzService.getAngebotById(angebotId);

        if (angebot == null) {
            Notification.show("Angebot nicht gefunden").addThemeVariants(NotificationVariant.LUMO_ERROR);
            event.forwardTo("marktplatz");
            return;
        }
        zeigeAngebot();
    }

    private void zeigeAngebot() {
        container.removeAll();
        Double schnitt = marktplatzService.getVerkaeuferDurchschnittBewertung(angebot.getVerkaeufer());
        String bewertung = "Noch keine Bewertungen";
        if (schnitt != null) {
            bewertung = "★ "+Math.round(schnitt*10)/10.0 + " von 5";
        }

        Button zurueck = new Button("Zurück zum Marktplatz",
                event -> getUI().ifPresent(ui->ui.navigate("marktplatz")));
        zurueck.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        H1 titel = new H1(angebot.getBuch().getTitel());
        titel.addClassName("marktplatz-titel");

        Image coverBild = new Image(angebot.getBuch().getCoverUrl(), "Cover");
        coverBild.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");
        Div cover = new Div(coverBild);
        cover.addClassName("marktplatz-cover-container");

        Paragraph preis = new Paragraph(angebot.getPreis()+" €");
        preis.addClassName("marktplatz-preis");

        String beschreibung = angebot.getBeschreibung();
        if (beschreibung == null || beschreibung.isBlank()){
            beschreibung = "Keine Beschreibung";
        }

        Button kaufenButton = new Button("Kaufen", event -> oeffneKaufDialog());
        kaufenButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        User aktuellerUser = authenticatedUser.get().orElse(null);
            if (aktuellerUser != null && angebot.getVerkaeufer().getId(). equals(aktuellerUser.getId())) {
                kaufenButton.setEnabled(false);
                kaufenButton.setText("Dein eigenes Angebot");
            }
        
        if (angebot.getStatus() != Angebot.Status.Aktiv) {
            kaufenButton.setEnabled(false);
            kaufenButton.setText("Bereits verkauft");
        }

        String datum = "unbekannt";
        if (angebot.getErstelltAm() != null) {
            datum = angebot.getErstelltAm().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"));
        }

        VerticalLayout infos = new VerticalLayout(
            titel, preis,
            new Paragraph("Zustand: "+angebot.getZustand().toString().replace("WieNeu", "Wie neu").replace("SehrGut", "Sehr gut")),
            new Paragraph("Verkäufer: " + anzeigename(angebot.getVerkaeufer())),
            new Paragraph("Bewertung: " + bewertung),
            new Paragraph("Beschreibung: " + beschreibung),
            new Paragraph("Eingestellt am: " + datum),
            kaufenButton);
        infos.setPadding(false);

        infos.addClassName("marktplatz-infos");
        HorizontalLayout karte = new HorizontalLayout(cover, infos);
        karte.addClassNames("marktplatz-karte","marktplatz-detail");

        container.add(zurueck,karte);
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

        private String anzeigename(User user){
            if (user == null || user.getProfil() == null) {
                return "Unbekannt";
            }
            String name = user.getProfil().getAnzeigename();
            if (name == null || name.isBlank()) {
                return "Unbekannt";
            }
            return name;
        }

        private void oeffneKaufDialog() {
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Kauf abschließen");

            Paragraph text = new Paragraph("Möchtest du das Buch '" + angebot.getBuch().getTitel() + "' für " + angebot.getPreis() + " € kaufen?");

            Select<Kauf.Zahlungsart> zahlungsartAuswahl = new Select<>();
            zahlungsartAuswahl.setItems(Kauf.Zahlungsart.values());
            zahlungsartAuswahl.setLabel("Zahlungsart");
            zahlungsartAuswahl.setItemLabelGenerator(z -> z.toString().replace("BarzahlungBeiAbholung", "Barzahlung bei Abholung"));

            dialog.add(text, zahlungsartAuswahl);

            Button abbrechen = new Button("Abbrechen", event -> dialog.close());
            Button jetztKaufen = new Button("Jetzt kaufen", event -> kaufen(dialog, zahlungsartAuswahl.getValue()));
            jetztKaufen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            dialog.getFooter().add(abbrechen, jetztKaufen);
            dialog.open();}


    private void kaufen(Dialog dialog, Kauf.Zahlungsart zahlungsart) {
        User kaeufer = authenticatedUser.get().orElse(null);
        if (kaeufer == null) {
            Notification.show("Bitte zuerst einloggen").addThemeVariants(NotificationVariant.LUMO_ERROR);
            return;
        }

        try {
            marktplatzService.kaufen(kaeufer, angebot.getId(), zahlungsart);
            Notification.show("Kauf erfolgreich abgeschlossen.").addThemeVariants(NotificationVariant.LUMO_SUCCESS);
            dialog.close();
            getUI().ifPresent(ui -> ui.navigate("marktplatz"));
        } catch (IllegalStateException fehler) {
            Notification.show(fehler.getMessage()).addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
    
}
