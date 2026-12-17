package com.softwareprojekt.gruppe8.marktplatz.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.konto.entity.User;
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

@PageTitle ("Marktplatz")
@Route(value = "marktplatz", layout = MainLayout.class)
@Menu (title = "Marktplatz", order = 300, icon = LineAwesomeIconUrl.STORE_SOLID)
@PermitAll
@StyleSheet ("styles/marktplatz/marktplatz.css")

public class MarktplatzView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final Div karten = new Div();
    private final Paragraph leerHinweis = new Paragraph("Es sind keine Angebote verfügbar.");
    private final TextField suchfeld = new TextField();
    private final Select<String> sortierung = new Select<>();
    private List<Angebot> alleAngebote = List.of();

    public MarktplatzView(MarktplatzService marktplatzService) {
        this.marktplatzService = marktplatzService;

        VerticalLayout container = erstelleContainer();

        H1 titel = new H1("Marktplatz");
        titel.addClassName("marktplatz-titel");
        Paragraph untertitel = new Paragraph("Gebrauchte Bücher kaufen und verkaufen");
        untertitel.addClassName("marktplatz-untertitel");
        
        Div kopf = new Div(titel, untertitel);
        kopf.addClassName("marktplatz-kopf");
        addComponentAtIndex(0, kopf);

        karten.addClassName("marktplatz-raster");
        container.add(erstelleHorizontalLayout(),leerHinweis, karten);
        updateList();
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

    private HorizontalLayout erstelleHorizontalLayout(){
        suchfeld.setPlaceholder("Titel suchen...");
        suchfeld.setPrefixComponent(VaadinIcon.SEARCH.create());
        suchfeld.setClearButtonVisible(true);
        suchfeld.setValueChangeMode(ValueChangeMode.EAGER);
        suchfeld.addValueChangeListener(event -> zeigeAngebote());

        sortierung.setItems("Neueste", "Preis aufsteigend", "Preis absteigend");
        sortierung.setValue("Neueste");
        sortierung.addValueChangeListener(event -> zeigeAngebote());

        Button verkaufen = new Button("Buch verkaufen", VaadinIcon.PLUS.create());
        verkaufen.addClickListener(event -> getUI().ifPresent(ui -> ui.navigate("marktplatz/buch-verkaufen")));
        verkaufen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        verkaufen.addClassName("marktplatz-leiste-button");

        HorizontalLayout leiste = new HorizontalLayout(suchfeld, sortierung, verkaufen);
        leiste.setWidthFull();
        leiste.setAlignItems(Alignment.CENTER);
        leiste.addClassName("marktplatz-leiste");

        return leiste;

    }

    private void updateList() {
        alleAngebote = marktplatzService.getAktiveAngebote();
        zeigeAngebote();
    }

    private void zeigeAngebote() {
        String suche = suchfeld.getValue().toLowerCase();

        List<Angebot> gefiltert = new ArrayList<>();
        for (Angebot angebot : alleAngebote) {
            if (angebot.getBuch().getTitel().toLowerCase().contains(suche)){
                gefiltert.add(angebot);
            }
        }

        if ("Preis aufsteigend".equals(sortierung.getValue())) {
            gefiltert.sort(Comparator.comparing(Angebot::getPreis));
        }
        else if ("Preis absteigend".equals(sortierung.getValue())){
            gefiltert.sort(Comparator.comparing(Angebot::getPreis).reversed());
        }
        else {
            gefiltert.sort(Comparator.comparing(Angebot::getId).reversed());
        }

        karten.removeAll();
        for(Angebot angebot : gefiltert){
            karten.add(erstelleAngebot(angebot));
        }
        leerHinweis.setVisible(gefiltert.isEmpty());
    }
    
    private Div erstelleAngebot(Angebot angebot) {
        Image cover = new Image(angebot.getBuch().getCoverUrl(), "Cover");
        cover.addClassName("angebot-cover");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");

        Span titel = new Span(angebot.getBuch().getTitel());
        titel.addClassName("angebot-titel");

        Span preis = new Span(angebot.getPreis() + " €");
        preis.addClassName("angebot-preis");

        Div angebotDiv = new Div(cover, titel, preis);
        angebotDiv.addClassName("angebot");
        angebotDiv.addClickListener(event ->
                getUI().ifPresent(ui -> ui.navigate("marktplatz/angebot/" + angebot.getId())));
        return angebotDiv;
    }
}