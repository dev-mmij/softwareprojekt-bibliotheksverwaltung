package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Wunschlisteneintrag;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.service.WunschlisteService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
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
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@PageTitle("Meine Wunschliste")
@Route(value = "wunschliste", layout = MainLayout.class)
@Menu(title = "Meine Wunschliste", order = 203)
@PermitAll
public class WunschlisteView extends VerticalLayout {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final WunschlisteService wunschlisteService;
    private final BibliothekService bibliothekService;
    private final BuchService buchService;
    private final AuthenticatedUser authenticatedUser;

    private final Grid<Wunschlisteneintrag> grid = new Grid<>(Wunschlisteneintrag.class, false);
    private final Span anzahl = new Span();
    private final Paragraph leerHinweis = new Paragraph(
            "Deine Wunschliste ist leer. Merke dir hier Bücher, die du lesen möchtest, aber noch nicht besitzt.");

    public WunschlisteView(WunschlisteService wunschlisteService,
                           BibliothekService bibliothekService,
                           BuchService buchService,
                           AuthenticatedUser authenticatedUser) {
        this.wunschlisteService = wunschlisteService;
        this.bibliothekService = bibliothekService;
        this.buchService = buchService;
        this.authenticatedUser = authenticatedUser;

        setSizeFull();
        configureGrid();

        Paragraph erklaerung = new Paragraph(
                "Bücher, die du dir merken möchtest, aber noch nicht besitzt. Hast du eines bekommen, übernimm es in deine Bibliothek.");
        erklaerung.getStyle().set("color", "var(--readly-text-sekundaer)");
        leerHinweis.getStyle().set("color", "var(--readly-text-sekundaer)");

        add(createKopfzeile(), erklaerung, leerHinweis, grid);

        updateList();
    }

    //Aufbau der Seite

    private HorizontalLayout createKopfzeile() {
        H2 titel = new H2("Meine Wunschliste");
        anzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        Button hinzufuegen = new Button("Buch hinzufügen", VaadinIcon.PLUS.create(), event -> oeffneHinzufuegenDialog());
        hinzufuegen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        hinzufuegen.getStyle().set("margin-left", "auto");

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, anzahl, hinzufuegen);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        return kopfzeile;
    }

    private void configureGrid() {
        grid.setSizeFull();

        grid.addColumn(wunsch -> wunsch.getBuch().getTitel())
                .setHeader("Titel")
                .setSortable(true);

        grid.addColumn(wunsch -> wunsch.getBuch().getAutoren().stream()
                        .map(Autor::getName)
                        .collect(Collectors.joining(", ")))
                .setHeader("Autoren");

        grid.addColumn(wunsch -> wunsch.getHinzugefuegtAm().format(DATUM))
                .setHeader("Hinzugefügt am")
                .setComparator(Wunschlisteneintrag::getHinzugefuegtAm);

        grid.addComponentColumn(wunsch -> {
            Button uebernehmen = new Button("In Bibliothek übernehmen", VaadinIcon.CHECK.create(),
                    event -> oeffneUebernehmenDialog(wunsch));
            uebernehmen.addThemeVariants(ButtonVariant.LUMO_SMALL);

            Button entfernen = new Button(VaadinIcon.TRASH.create(), event -> entfernen(wunsch));
            entfernen.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR);
            entfernen.setAriaLabel("Von der Wunschliste entfernen");
            entfernen.setTooltipText("Von der Wunschliste entfernen");

            HorizontalLayout aktionen = new HorizontalLayout(uebernehmen, entfernen);
            aktionen.setAlignItems(FlexComponent.Alignment.CENTER);
            return aktionen;
        }).setHeader("").setFlexGrow(0);

        grid.getColumns().forEach(spalte -> spalte.setAutoWidth(true));
    }

    //Daten laden

    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            List<Wunschlisteneintrag> wunschliste = wunschlisteService.getWunschliste(user);
            grid.setItems(wunschliste);

            anzahl.setText(wunschliste.size() + (wunschliste.size() == 1 ? " Buch" : " Bücher"));
            leerHinweis.setVisible(wunschliste.isEmpty());
            grid.setVisible(!wunschliste.isEmpty());
        });
    }

    //Dialog "Buch hinzufuegen"

    private void oeffneHinzufuegenDialog() {
        authenticatedUser.get().ifPresent(user -> {
            // Buecher, die schon in der Bibliothek oder auf der Wunschliste stehen, nicht anbieten
            Set<Long> schonVorhanden = Stream.concat(
                            bibliothekService.getBibliothek(user).stream().map(e -> e.getBuch().getId()),
                            wunschlisteService.getWunschliste(user).stream().map(w -> w.getBuch().getId()))
                    .collect(Collectors.toSet());

            List<Buch> verfuegbar = buchService.findAllBuecher().stream()
                    .filter(buch -> !schonVorhanden.contains(buch.getId()))
                    .sorted(Comparator.comparing(Buch::getTitel))
                    .toList();

            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Buch auf die Wunschliste setzen");

            ComboBox<Buch> buchAuswahl = new ComboBox<>("Buch");
            buchAuswahl.setItems(verfuegbar);
            buchAuswahl.setItemLabelGenerator(Buch::getTitel);
            buchAuswahl.setPlaceholder("Titel suchen …");
            buchAuswahl.setWidthFull();
            dialog.add(buchAuswahl);

            Button abbrechen = new Button("Abbrechen", event -> dialog.close());

            Button speichern = new Button("Hinzufügen", event -> {
                Buch buch = buchAuswahl.getValue();
                if (buch == null) {
                    buchAuswahl.setErrorMessage("Bitte ein Buch auswählen.");
                    buchAuswahl.setInvalid(true);
                    return;
                }
                try {
                    wunschlisteService.buchHinzufuegen(user, buch);
                    Notification erfolg = Notification.show(
                            "„" + buch.getTitel() + "“ steht jetzt auf deiner Wunschliste.", 3000, Notification.Position.BOTTOM_START);
                    erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    dialog.close();
                    updateList();
                } catch (IllegalStateException fehler) {
                    buchAuswahl.setErrorMessage(fehler.getMessage());
                    buchAuswahl.setInvalid(true);
                }
            });
            speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

            dialog.getFooter().add(abbrechen, speichern);
            dialog.open();
        });
    }

    //Dialog "In Bibliothek uebernehmen"

    private void oeffneUebernehmenDialog(Wunschlisteneintrag wunsch) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("In Bibliothek übernehmen");

        Paragraph text = new Paragraph("„" + wunsch.getBuch().getTitel()
                + "“ wird in deine Bibliothek übernommen und von der Wunschliste entfernt.");

        Select<Lesestatus> statusAuswahl = new Select<>();
        statusAuswahl.setLabel("Lesestatus");
        statusAuswahl.setItems(Lesestatus.values());
        statusAuswahl.setItemLabelGenerator(status -> status != null ? status.getAnzeigename() : "Ohne Status");
        statusAuswahl.setEmptySelectionAllowed(true);
        statusAuswahl.setEmptySelectionCaption("Ohne Status");
        statusAuswahl.setValue(Lesestatus.MOECHTE_ICH_LESEN);
        statusAuswahl.setWidthFull();

        VerticalLayout inhalt = new VerticalLayout(text, statusAuswahl);
        inhalt.setPadding(false);
        dialog.add(inhalt);

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button uebernehmen = new Button("Übernehmen", event -> {
            authenticatedUser.get().ifPresent(user -> {
                try {
                    wunschlisteService.inBibliothekUebernehmen(user, wunsch.getId(), statusAuswahl.getValue());
                    Notification erfolg = Notification.show(
                            "„" + wunsch.getBuch().getTitel() + "“ ist jetzt in deiner Bibliothek.", 3000, Notification.Position.BOTTOM_START);
                    erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    dialog.close();
                    updateList();
                } catch (IllegalStateException | IllegalArgumentException fehler) {
                    Notification hinweis = Notification.show(fehler.getMessage(), 4000, Notification.Position.MIDDLE);
                    hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
                }
            });
        });
        uebernehmen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechen, uebernehmen);
        dialog.open();
    }

    //Entfernen

    private void entfernen(Wunschlisteneintrag wunsch) {
        authenticatedUser.get().ifPresent(user -> {
            try {
                wunschlisteService.buchEntfernen(user, wunsch.getId());
                Notification.show("„" + wunsch.getBuch().getTitel() + "“ von der Wunschliste entfernt.",
                        3000, Notification.Position.BOTTOM_START);
                updateList();
            } catch (IllegalStateException | IllegalArgumentException fehler) {
                Notification hinweis = Notification.show(fehler.getMessage(), 4000, Notification.Position.MIDDLE);
                hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
    }
}