package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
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
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.html.Paragraph;
import java.util.Set;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@PageTitle("Meine Bibliothek")
@Route(value = "bibliothek", layout = MainLayout.class)
@PermitAll

public class BibliothekView extends VerticalLayout {

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final BibliothekService bibliothekService;
    private final BuchService buchService;
    private final AuthenticatedUser authenticatedUser;
    private final RegalService regalService;

    private final Grid<Bibliothekseintrag> grid = new Grid<>(Bibliothekseintrag.class, false);
    private final Span anzahl = new Span();

    public BibliothekView(BibliothekService bibliothekService,
                          BuchService buchService,
                          RegalService regalService,
                          AuthenticatedUser authenticatedUser) {
        this.bibliothekService = bibliothekService;
        this.buchService = buchService;
        this.regalService = regalService;
        this.authenticatedUser = authenticatedUser;
        setSizeFull();
        configureGrid();
        add(createKopfzeile(), grid);
        updateList();
    }

    private HorizontalLayout createKopfzeile() {
        H2 titel = new H2("Alle Bücher");
        anzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        Button hinzufuegen = new Button("Buch hinzufügen", VaadinIcon.PLUS.create());
        hinzufuegen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        hinzufuegen.addClickListener(event -> oeffneHinzufuegenDialog());
        hinzufuegen.getStyle().set("margin-left", "auto");

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, anzahl,hinzufuegen);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        return kopfzeile;
    }

    private void configureGrid() {
        grid.setSizeFull();
        grid.addColumn(eintrag -> eintrag.getBuch().getTitel()).setHeader("Titel").setSortable(true);
        grid.addColumn(eintrag -> eintrag.getBuch().getAutoren().stream().map(Autor::getName)
                .collect(Collectors.joining(", "))).setHeader("Autoren");
        grid.addColumn(eintrag -> eintrag.getLesestatus() != null ? eintrag.getLesestatus()
                // Bücher ohne Status bekommen einen Strich
                .getAnzeigename() : "-").setHeader("Lesestatus").setSortable(true);
        grid.addColumn(eintrag -> eintrag.getHinzugefuegtAm().format(DATUM)).setHeader("Hinzugefügt am")
                .setComparator(Bibliothekseintrag::getHinzugefuegtAm);
        grid.addComponentColumn(eintrag -> {
            Button verwalten = new Button(VaadinIcon.EDIT.create(), event -> oeffneVerwaltenDialog(eintrag));
            verwalten.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
            verwalten.setAriaLabel("Buch verwalten");
            verwalten.setTooltipText("Buch verwalten");
            return verwalten;
        }).setHeader("").setFlexGrow(0);
        grid.getColumns().forEach(spalte -> spalte.setAutoWidth(true));
    }

    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            List<Bibliothekseintrag> eintraege = bibliothekService.getBibliothek(user);
            grid.setItems(eintraege);
            anzahl.setText(eintraege.size() + " Bücher");
        });
    }

    private void oeffneHinzufuegenDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buch zur Bibliothek hinzufügen");

        // Bücher die schon in der Bibliothek sind gar nicht erst anbieten
        Set<Long> schonInBibliothek = authenticatedUser.get()
                .map(bibliothekService::ladeBuchIdsInBibliothek)
                .orElse(Set.of());

        ComboBox<Buch> buchAuswahl = new ComboBox<>("Buch");
        buchAuswahl.setItems(buchService.findAllBuecher().stream()
                .filter(buch -> !schonInBibliothek.contains(buch.getId()))
                .toList());
        buchAuswahl.setItemLabelGenerator(Buch::getTitel);
        buchAuswahl.setPlaceholder("Titel suchen ...");
        buchAuswahl.setWidthFull();

        Select<Lesestatus> statusAuswahl = new Select<>();
        statusAuswahl.setLabel("Lesestatus");
        statusAuswahl.setItems(Lesestatus.values());
        statusAuswahl.setItemLabelGenerator(status -> status != null ? status.getAnzeigename() : "Ohne Status");
        statusAuswahl.setEmptySelectionAllowed(true);
        statusAuswahl.setEmptySelectionCaption("Ohne Status");
        statusAuswahl.setWidthFull();

        // Formular-Objekt und Binder, wie beim Regal-Dialog
        Bibliothekseintrag formular = new Bibliothekseintrag();
        Binder<Bibliothekseintrag> binder = new Binder<>(Bibliothekseintrag.class);
        binder.forField(buchAuswahl)
                .asRequired("Bitte ein Buch auswählen.")
                .bind(Bibliothekseintrag::getBuch, Bibliothekseintrag::setBuch);
        binder.forField(statusAuswahl)
                .bind(Bibliothekseintrag::getLesestatus, Bibliothekseintrag::setLesestatus);
        binder.setBean(formular);

        VerticalLayout inhalt = new VerticalLayout(buchAuswahl, statusAuswahl);
        inhalt.setPadding(false);
        dialog.add(inhalt);

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button speichern = new Button("Hinzufügen", event -> {
            if (!binder.validate().isOk()) {
                return;
            }
            Buch buch = formular.getBuch();
            authenticatedUser.get().ifPresent(user -> {
                try {
                    bibliothekService.buchHinzufuegen(user, buch, formular.getLesestatus());
                    Notification erfolg = Notification.show(
                            "„" + buch.getTitel() + "“ wurde hinzugefügt.", 3000, Notification.Position.BOTTOM_START);
                    erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    dialog.close();
                    updateList();
                } catch (IllegalStateException fehler) {
                    buchAuswahl.setErrorMessage(fehler.getMessage());
                    buchAuswahl.setInvalid(true);
                }
            });
        });
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(abbrechen, speichern);
        dialog.open();
    }
    private void oeffneVerwaltenDialog(Bibliothekseintrag eintrag) {
        User user = authenticatedUser.get().orElse(null);
        if (user == null) {
            return;
        }
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buch verwalten");
        Paragraph buchTitel = new Paragraph(eintrag.getBuch().getTitel());
        buchTitel.getStyle().set("font-weight", "600");

        //Lesestatus
        Select<Lesestatus> statusAuswahl = new Select<>();
        statusAuswahl.setLabel("Lesestatus");
        statusAuswahl.setItems(Lesestatus.values());
        statusAuswahl.setItemLabelGenerator(status -> status != null ? status.getAnzeigename() : "Ohne Status");
        statusAuswahl.setEmptySelectionAllowed(true);
        statusAuswahl.setEmptySelectionCaption("Ohne Status");
        statusAuswahl.setValue(eintrag.getLesestatus());
        statusAuswahl.setWidthFull();

        //Regale
        List<Regal> alleRegale = regalService.getRegale(user);
        CheckboxGroup<Regal> regalAuswahl = new CheckboxGroup<>("In Regalen");
        regalAuswahl.setItems(alleRegale);
        regalAuswahl.setItemLabelGenerator(Regal::getName);
        regalAuswahl.setValue(alleRegale.stream().filter(regal -> regal.getEintraege().stream()
                // die Regale vorher anhaken in denen das Buch schon steht (Vergleich über die ID)
                .anyMatch(e -> e.getId().equals(eintrag.getId()))).collect(Collectors.toSet()));
        VerticalLayout inhalt = new VerticalLayout(buchTitel, statusAuswahl);
        inhalt.setPadding(false);
        if (alleRegale.isEmpty()) {
            inhalt.add(new Paragraph("Du hast noch keine Regale angelegt."));
        } else {
            inhalt.add(regalAuswahl);
        }
        dialog.add(inhalt);

        //Buttons
        Button entfernen = new Button("Aus Bibliothek entfernen", VaadinIcon.TRASH.create(),
                event -> oeffneEntfernenAbfrage(eintrag,dialog));
        entfernen.addThemeVariants(ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
        entfernen.getStyle().set("margin-right", "auto");

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());
        // erst beim Speichern wird alles an die Datenbank geschickt, nicht bei jeder Änderung
        Button speichern = new Button("Speichern", event -> {
            try {
                bibliothekService.lesestatusAendern(user, eintrag.getId(), statusAuswahl.getValue());
                Set<Long> regalIDs = regalAuswahl.getValue().stream().map(Regal::getId).collect(Collectors.toSet());
                regalService.regalZuordnungSetzen(user, eintrag.getId(), regalIDs);

                Notification erfolg = Notification.show("Änderungen gespeichert.", 3000, Notification.Position.MIDDLE);
                erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                dialog.close();
                updateList();
            } catch (IllegalStateException | IllegalArgumentException fehler) {
                Notification hinweis = Notification.show (fehler.getMessage(), 4000, Notification.Position.MIDDLE);
                hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        dialog.getFooter().add(entfernen, abbrechen, speichern);
        dialog.open();
    }

    private void oeffneEntfernenAbfrage(Bibliothekseintrag eintrag, Dialog verwaltenDialog) {
        Dialog abfrage = new Dialog();
        abfrage.setHeaderTitle("Buch entfernen?");
        abfrage.add(new Paragraph("„" + eintrag.getBuch().getTitel()
                + "“ wird aus deiner Bibliothek und aus allen Regalen entfernt."));

        Button abbrechen = new Button("Abbrechen", event -> abfrage.close());
        Button bestaetigen = new Button("Entfernen", event -> {
            authenticatedUser.get().ifPresent(user -> {
                try {
                    bibliothekService.buchEntfernen(user, eintrag.getId());
                    Notification.show("Buch entfernt.", 3000, Notification.Position.BOTTOM_START);
                    abfrage.close();
                    verwaltenDialog.close();
                    updateList();
                } catch (IllegalStateException | IllegalArgumentException fehler) {
                    Notification hinweis = Notification.show(fehler.getMessage(), 4000, Notification.Position.MIDDLE);
                    hinweis.addThemeVariants(NotificationVariant.LUMO_ERROR);
                }
            });
        });
        bestaetigen.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        abfrage.getFooter().add(abbrechen, bestaetigen);
        abfrage.open();
    }
}
