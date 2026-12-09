package com.softwareprojekt.gruppe8.marktplatz.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.marktplatz.entity.Angebot;
import com.softwareprojekt.gruppe8.marktplatz.service.MarktplatzService;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.Menu;
import jakarta.annotation.security.PermitAll;
import java.util.List;

@PageTitle ("Marktplatz")
@Route(value = "marktplatz", layout = MainLayout.class)
@Menu (title = "Marktplatz", order = 300)
@PermitAll

public class MarktplatzView extends VerticalLayout {

    private final MarktplatzService marktplatzService;
    private final Grid<Angebot> grid = new Grid<>(Angebot.class, false);
    private final Paragraph leerHinweis = new Paragraph("Es sind keine Angebote verfügbar.");

    public MarktplatzView(MarktplatzService marktplatzService) {
        this.marktplatzService = marktplatzService;

        setSizeFull();
        configureGrid();
        add(new H2("Marktplatz"),leerHinweis, grid);
        updateList();
    }

    private void configureGrid() {
        grid.setSizeFull();

        grid.addComponentColumn(angebot -> {
            Image cover = new Image(angebot.getBuch().getCoverUrl(), "Cover");
            cover.setHeight("80px");
            return cover;
        });
        grid.addColumn(angebot -> angebot.getBuch().getTitel()).setHeader("Titel").setSortable(true);
        grid.addColumn(Angebot::getZustand).setHeader("Zustand");
        grid.addColumn(angebot -> angebot.getPreis()+" €").setHeader("Preis").setComparator(Angebot::getPreis);
        grid.addColumn(angebot -> {
            var profil = angebot.getVerkaeufer().getProfil();
            return profil != null && profil.getAnzeigename() != null
                    ? profil.getAnzeigename()
                    : "-";
        }).setHeader("Verkäufer");
        grid.getColumns().forEach(col -> col.setAutoWidth(true));

        grid.addItemClickListener(event -> {
            getUI().ifPresent(ui -> ui.navigate("marktplatz/angebot/" + event.getItem().getId()));
        });
    }

    private void updateList() {
        List<Angebot> angebote = marktplatzService.getAktiveAngebote();
        grid.setItems(angebote);
        leerHinweis.setVisible(angebote.isEmpty());
        grid.setVisible(!angebote.isEmpty());
    }
}