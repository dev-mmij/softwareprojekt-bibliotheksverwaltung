package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@PageTitle("Meine Readlist")
@Route(value = "readlist", layout = MainLayout.class)
@PermitAll
public class ReadlistView extends VerticalLayout {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;

    private final Grid<Bibliothekseintrag> grid = new Grid<>(Bibliothekseintrag.class, false);
    private final Span anzahl = new Span();
    private final Paragraph leerHinweis = new Paragraph(
            "Deine Readlist ist leer. Setze in „Meine Bibliothek“ ein Buch auf „Möchte ich lesen“, damit es hier erscheint.");

    // die aktuelle Liste merken, brauche ich für die Pfeile
    private List<Bibliothekseintrag> readlist = new ArrayList<>();

    public ReadlistView(BibliothekService bibliothekService, AuthenticatedUser authenticatedUser) {
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;

        setSizeFull();
        configureGrid();

        leerHinweis.getStyle().set("color", "var(--readly-text-sekundaer)");

        add(createKopfzeile(), leerHinweis, grid);

        updateList();
    }

    //Aufbau der Seite

    private HorizontalLayout createKopfzeile() {
        H2 titel = new H2("Readlist");
        anzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, anzahl);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        return kopfzeile;
    }

    private void configureGrid() {
        grid.setSizeFull();

        grid.addColumn(Bibliothekseintrag::getReadlistPosition)
                .setHeader("#")
                .setFlexGrow(0);

        grid.addColumn(eintrag -> eintrag.getBuch().getTitel())
                .setHeader("Titel");

        grid.addColumn(eintrag -> eintrag.getBuch().getAutoren().stream()
                        .map(Autor::getName)
                        .collect(Collectors.joining(", ")))
                .setHeader("Autoren");

        grid.addColumn(eintrag -> eintrag.getBuch().getSeitenzahl() != null
                        ? String.valueOf(eintrag.getBuch().getSeitenzahl())
                        : "–")
                .setHeader("Seiten");

        grid.addColumn(eintrag -> eintrag.getHinzugefuegtAm().format(DATUM))
                .setHeader("Hinzugefügt am");

        grid.addComponentColumn(this::createAktionen)
                .setHeader("")
                .setFlexGrow(0);

        grid.getColumns().forEach(spalte -> spalte.setAutoWidth(true));
    }

    private HorizontalLayout createAktionen(Bibliothekseintrag eintrag) {
        Integer position = eintrag.getReadlistPosition();

        // das erste Buch kann nicht weiter hoch und das letzte nicht weiter runter
        Button hoch = new Button(VaadinIcon.ARROW_UP.create(), event -> verschieben(eintrag, -1));
        hoch.setEnabled(position != null && position > 1);
        hoch.setAriaLabel("Nach oben");
        hoch.setTooltipText("Nach oben");

        Button runter = new Button(VaadinIcon.ARROW_DOWN.create(), event -> verschieben(eintrag, +1));
        runter.setEnabled(position != null && position < readlist.size());
        runter.setAriaLabel("Nach unten");
        runter.setTooltipText("Nach unten");

        Button lesen = new Button(VaadinIcon.OPEN_BOOK.create(),
                event -> statusSetzen(eintrag, Lesestatus.LESE_ICH_GERADE, "Viel Spaß beim Lesen!"));
        lesen.setAriaLabel("Lesen beginnen");
        lesen.setTooltipText("Lesen beginnen");

        // Status auf null = Buch bleibt in der Bibliothek, ist nur nicht mehr auf der Readlist
        Button entfernen = new Button(VaadinIcon.CLOSE_SMALL.create(),
                event -> statusSetzen(eintrag, null, "Von der Readlist genommen."));
        entfernen.addThemeVariants(ButtonVariant.LUMO_ERROR);
        entfernen.setAriaLabel("Von der Readlist nehmen");
        entfernen.setTooltipText("Von der Readlist nehmen");

        for (Button button : List.of(hoch, runter, lesen, entfernen)) {
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        }

        HorizontalLayout aktionen = new HorizontalLayout(hoch, runter, lesen, entfernen);
        aktionen.setSpacing(false);
        return aktionen;
    }

    //Daten laden

    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            readlist = bibliothekService.getReadlist(user);
            grid.setItems(readlist);

            anzahl.setText(readlist.size() + (readlist.size() == 1 ? " Buch" : " Bücher"));
            // wenn die Liste leer ist den Hinweis zeigen statt einer leeren Tabelle
            leerHinweis.setVisible(readlist.isEmpty());
            grid.setVisible(!readlist.isEmpty());
        });
    }

    //Aktionen
    // richtung -1 = nach oben, +1 = nach unten
    private void verschieben(Bibliothekseintrag eintrag, int richtung) {
        List<Long> ids = new ArrayList<>(readlist.stream().map(Bibliothekseintrag::getId).toList());

        int alteStelle = ids.indexOf(eintrag.getId());
        int neueStelle = alteStelle + richtung;
        if (neueStelle < 0 || neueStelle >= ids.size()) {
            return;
        }

        // die zwei Bücher tauschen und dann die neue Reihenfolge speichern
        Collections.swap(ids, alteStelle, neueStelle);

        authenticatedUser.get().ifPresent(user -> {
            bibliothekService.readlistReihenfolgeAendern(user, ids);
            updateList();
        });
    }

    private void statusSetzen(Bibliothekseintrag eintrag, Lesestatus neuerStatus, String meldung) {
        authenticatedUser.get().ifPresent(user -> {
            try {
                bibliothekService.lesestatusAendern(user, eintrag.getId(), neuerStatus);
                Notification.show(meldung, 3000, Notification.Position.BOTTOM_START);
                updateList();
            } catch (IllegalStateException | IllegalArgumentException fehler) {
                Notification hinweis = Notification.show(fehler.getMessage(), 4000, Notification.Position.MIDDLE);
                hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
    }
}