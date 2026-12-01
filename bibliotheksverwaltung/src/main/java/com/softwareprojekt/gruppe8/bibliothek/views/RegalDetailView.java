package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@PageTitle("Regal")
@Route(value = "regale/:regalId", layout = MainLayout.class)
@PermitAll
public class RegalDetailView extends VerticalLayout implements BeforeEnterObserver {

    private final RegalService regalService;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;

    private final H2 titel = new H2();
    private final Paragraph beschreibung = new Paragraph();
    private final Grid<Bibliothekseintrag> grid = new Grid<>(Bibliothekseintrag.class, false);

    private Long regalId;
    private List<Bibliothekseintrag> eintraegeImRegal = new ArrayList<>();

    public RegalDetailView(RegalService regalService,
                           BibliothekService bibliothekService,
                           AuthenticatedUser authenticatedUser) {
        this.regalService = regalService;
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;

        setSizeFull();
        configureGrid();

        Button zurueck = new Button("Zurück zu den Regalen", VaadinIcon.ARROW_LEFT.create(),
                event -> getUI().ifPresent(ui -> ui.navigate("meine-bibliothek", QueryParameters.of("tab", "regale"))));
        zurueck.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        beschreibung.getStyle().set("color", "var(--readly-text-sekundaer)");

        add(zurueck, createKopfzeile(), beschreibung, grid);
    }

    //Wird beim Aufruf der Seite ausgeführt

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        try {
            regalId = Long.valueOf(event.getRouteParameters().get("regalId").orElseThrow());
            ladeRegal();
        } catch (RuntimeException fehler) {
            // ungueltige ID, Regal existiert nicht oder gehoert jemand anderem
            Notification hinweis = Notification.show("Dieses Regal wurde nicht gefunden.", 4000, Notification.Position.MIDDLE);
            hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
            event.forwardTo(MeineBibliothekView.class);
        }
    }

    //Aufbau der Seite

    private HorizontalLayout createKopfzeile() {
        Button hinzufuegen = new Button("Bücher hinzufügen", VaadinIcon.PLUS.create(), event -> oeffneHinzufuegenDialog());
        hinzufuegen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        hinzufuegen.getStyle().set("margin-left", "auto");

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, hinzufuegen);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        return kopfzeile;
    }

    private void configureGrid() {
        grid.setSizeFull();

        grid.addColumn(eintrag -> eintrag.getBuch().getTitel())
                .setHeader("Titel")
                .setSortable(true);

        grid.addColumn(eintrag -> eintrag.getBuch().getAutoren().stream()
                        .map(Autor::getName)
                        .collect(Collectors.joining(", ")))
                .setHeader("Autoren");

        grid.addColumn(eintrag -> eintrag.getLesestatus() != null
                        ? eintrag.getLesestatus().getAnzeigename()
                        : "–")
                .setHeader("Lesestatus")
                .setSortable(true);

        grid.addComponentColumn(eintrag -> {
            Button herausnehmen = new Button(VaadinIcon.CLOSE_SMALL.create(), event -> ausRegalEntfernen(eintrag));
            herausnehmen.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR);
            herausnehmen.setAriaLabel("Aus Regal entfernen");
            herausnehmen.setTooltipText("Aus Regal entfernen");
            return herausnehmen;
        }).setHeader("").setFlexGrow(0);

        grid.getColumns().forEach(spalte -> spalte.setAutoWidth(true));
    }

    //Daten laden

    private void ladeRegal() {
        authenticatedUser.get().ifPresent(user -> {
            Regal regal = regalService.getRegalMitBuechern(user, regalId);

            titel.setText(regal.getName());

            String text = regal.getBeschreibung();
            beschreibung.setText(text != null ? text : "");
            beschreibung.setVisible(text != null && !text.isBlank());

            eintraegeImRegal = regal.getEintraege().stream()
                    .sorted(Comparator.comparing((Bibliothekseintrag e) -> e.getBuch().getTitel()))
                    .toList();
            grid.setItems(eintraegeImRegal);
        });
    }

    //Bücher herausnehmen

    private void ausRegalEntfernen(Bibliothekseintrag eintrag) {
        authenticatedUser.get().ifPresent(user -> {
            regalService.buchEntfernen(user, regalId, eintrag.getId());
            Notification.show("„" + eintrag.getBuch().getTitel() + "“ aus dem Regal genommen.",
                    3000, Notification.Position.BOTTOM_START);
            ladeRegal();
        });
    }

    //Dialog Bücher hinzufügen

    private void oeffneHinzufuegenDialog() {
        authenticatedUser.get().ifPresent(user -> {
            // IDs der Bücher die schon im Regal sind, damit sie nicht nochmal angeboten werden
            Set<Long> schonImRegal = eintraegeImRegal.stream()
                    .map(Bibliothekseintrag::getId)
                    .collect(Collectors.toSet());

            // Nur Buecher aus der eigenen Bibliothek, die noch nicht in diesem Regal stehen
            List<Bibliothekseintrag> verfuegbar = bibliothekService.getBibliothek(user).stream()
                    .filter(e -> !schonImRegal.contains(e.getId()))
                    .sorted(Comparator.comparing((Bibliothekseintrag e) -> e.getBuch().getTitel()))
                    .toList();

            if (verfuegbar.isEmpty()) {
                Notification.show("Alle Bücher aus deiner Bibliothek stehen schon in diesem Regal.",
                        4000, Notification.Position.MIDDLE);
                return;
            }

            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Bücher hinzufügen");

            MultiSelectComboBox<Bibliothekseintrag> auswahl = new MultiSelectComboBox<>("Bücher aus deiner Bibliothek");
            auswahl.setItems(verfuegbar);
            auswahl.setItemLabelGenerator(e -> e.getBuch().getTitel());
            auswahl.setWidthFull();
            dialog.add(auswahl);

            Button abbrechen = new Button("Abbrechen", event -> dialog.close());

            Button speichern = new Button("Hinzufügen", event -> {
                if (auswahl.getValue().isEmpty()) {
                    auswahl.setErrorMessage("Bitte mindestens ein Buch auswählen.");
                    auswahl.setInvalid(true);
                    return;
                }

                for (Bibliothekseintrag eintrag : auswahl.getValue()) {
                    regalService.buchHinzufuegen(user, regalId, eintrag.getId());
                }

                Notification erfolg = Notification.show(
                        auswahl.getValue().size() + " Buch/Bücher hinzugefügt.", 3000, Notification.Position.BOTTOM_START);
                erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                ladeRegal();
            });
            speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            dialog.getFooter().add(abbrechen, speichern);
            dialog.open();
        });
    }
}