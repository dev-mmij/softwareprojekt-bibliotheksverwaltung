package com.softwareprojekt.gruppe8.marktplatz.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.data.value.ValueChangeMode;
import jakarta.annotation.security.PermitAll;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

//alle aktiven Angebote als Kacheln im Shop
//Cover Titel und Preis mit suche
//Route = 
//Menu eintrag Marktplatz mit Laden Icon
//PermitAll für angemeldete User

@PageTitle ("Marktplatz")
@Route(value = "marktplatz", layout = MainLayout.class)
@Menu (title = "Marktplatz", order = 300, icon = LineAwesomeIconUrl.STORE_SOLID)
@PermitAll
@StyleSheet ("styles/marktplatz/marktplatz.css")

public class MarktplatzView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final Div karten = new Div(); // Bereich für Angebots Kacheln
    private final Paragraph leerHinweis = new Paragraph("Es sind keine Angebote verfügbar.");// Wenn kein passendes Angebot
    private final TextField suchfeld = new TextField();
    private final Select<String> sortierung = new Select<>(); 
    private List<Angebot> alleAngebote = List.of(); 

    //Konstruktor baut Seite auf und lädt die Angebote
    public MarktplatzView(MarktplatzService marktplatzService) {
        this.marktplatzService = marktplatzService;

        VerticalLayout container = erstelleContainer();

        //Überschrift und Untertitel
        H1 titel = new H1("Marktplatz");
        titel.addClassName("marktplatz-titel");
        Paragraph untertitel = new Paragraph("Gebrauchte Bücher kaufen und verkaufen");
        untertitel.addClassName("marktplatz-untertitel");
        
        //Kopf oben links setzten
        Div kopf = new Div(titel, untertitel);
        kopf.addClassName("marktplatz-kopf");
        addComponentAtIndex(0, kopf);

        karten.addClassName("marktplatz-raster");
        container.add(erstelleHorizontalLayout(),leerHinweis, karten);
        updateList();
    }

    //richtet Seite ein und erstellt inneren Container
    private VerticalLayout erstelleContainer() {
        setWidthFull();
        setPadding(false);
        addClassName("marktplatz-seite");

        VerticalLayout container = new VerticalLayout();
        container.addClassName("marktplatz-container");
        add(container);
        return container;
    }

    // Leiste Über Kacheln für Suchfeld, Sortierung und verkaufen Button
    private HorizontalLayout erstelleHorizontalLayout(){
        suchfeld.setPlaceholder("Titel suchen...");
        suchfeld.setPrefixComponent(VaadinIcon.SEARCH.create());
        suchfeld.setClearButtonVisible(true);
        suchfeld.setValueChangeMode(ValueChangeMode.EAGER); // beim tippen gesucht nicht erst nach fertiger Eingabe
        suchfeld.addValueChangeListener(event -> zeigeAngebote());

        //sortierung mit 3 möglichkeiten: neuste, Preis auf oder absteigend 
        sortierung.setItems("Neueste", "Preis aufsteigend", "Preis absteigend");
        sortierung.setValue("Neueste");
        sortierung.addValueChangeListener(event -> zeigeAngebote());

        //Button führt zur Seite Buch verkaufen
        Button verkaufen = new Button("Buch verkaufen", VaadinIcon.PLUS.create());
        verkaufen.addClickListener(event -> getUI().ifPresent(ui -> ui.navigate("marktplatz/buch-verkaufen")));
        verkaufen.addThemeVariants(ButtonVariant.LUMO_PRIMARY); //Hauptbutton farbig gefüllt
        verkaufen.addClassName("marktplatz-leiste-button");

        //Alles Nebeneinander aber für kleineren Bildschirm runterrutschen
        HorizontalLayout leiste = new HorizontalLayout(suchfeld, sortierung, verkaufen);
        leiste.setWidthFull();
        leiste.setAlignItems(Alignment.CENTER);
        leiste.addClassName("marktplatz-leiste");

        return leiste;

    }

    //lädt und zeigt alle AKtven Angebote
    private void updateList() {
        alleAngebote = marktplatzService.getAktiveAngebote();
        zeigeAngebote();
    }

    //Zeigt angebote gefiltert und sortiert
    private void zeigeAngebote() {
        String suche = suchfeld.getValue().toLowerCase();

        //Anzeige wo Buchtitel = Suchtext
        List<Angebot> gefiltert = new ArrayList<>();
        for (Angebot angebot : alleAngebote) {
            if (angebot.getBuch().getTitel().toLowerCase().contains(suche)){
                gefiltert.add(angebot);
            }
        }
        
        //Nach auswahl sortieren
        if ("Preis aufsteigend".equals(sortierung.getValue())) {
            gefiltert.sort(Comparator.comparing(Angebot::getPreis));
        }
        else if ("Preis absteigend".equals(sortierung.getValue())){
            gefiltert.sort(Comparator.comparing(Angebot::getPreis).reversed());
        }
        else {
            gefiltert.sort(Comparator.comparing(Angebot::getId).reversed());
        }

        //alte entfernen neue hinzufügen
        karten.removeAll();
        for(Angebot angebot : gefiltert){
            karten.add(erstelleAngebot(angebot));
        }

        //zeigen wenn mit filter nichts vorhanden
        leerHinweis.setVisible(gefiltert.isEmpty());
    }
    
    //baut Kachel für Angebot mt Cover, Titel und Preis und klick öffnet Detailseite
    private Div erstelleAngebot(Angebot angebot) {
        Image cover = new Image(angebot.getBuch().getCoverUrl(), "Cover");
        cover.addClassName("angebot-cover");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'"); //platzhalter, wenn bild nicht geladen wird

        //Span wegen einfachem aussehen ohne eigenes Aussehen oder lücken
        Span titel = new Span(angebot.getBuch().getTitel());
        titel.addClassName("angebot-titel");

        Span preis = new Span(angebot.getPreis() + " €");
        preis.addClassName("angebot-preis");

        //alles in einen Kasten
        Div angebotDiv = new Div(cover, titel, preis);
        angebotDiv.addClassName("angebot");
        angebotDiv.addClickListener(event ->
                getUI().ifPresent(ui -> ui.navigate("marktplatz/angebot/" + angebot.getId())));
        return angebotDiv;
    }
}