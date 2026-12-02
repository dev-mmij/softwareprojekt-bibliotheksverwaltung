package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.time.format.DateTimeFormatter;
import java.util.List;

@PageTitle("Meine Regale")
@Route(value = "regale", layout = MainLayout.class)
@PermitAll
public class RegalView extends VerticalLayout{

    private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final RegalService regalService;
    private final AuthenticatedUser authenticatedUser;

    private final Grid<Regal> grid = new Grid<>(Regal.class, false);
    private final Span anzahl = new Span();

    public RegalView(RegalService regalService, AuthenticatedUser authenticatedUser) {
        this.regalService = regalService;
        this.authenticatedUser = authenticatedUser;

        setSizeFull();
        configureGrid();

        add(createKopfzeile(), grid);

        updateList();
    }

    //Aufbau der Seite
    private HorizontalLayout createKopfzeile() {
        H2 titel = new H2("Regale");

        anzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        Button neuesRegal = new Button("Neues Regal", VaadinIcon.PLUS.create(), event -> oeffneRegalDialog(null));
        neuesRegal.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        neuesRegal.getStyle().set("margin-left", "auto");

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, anzahl, neuesRegal);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        return kopfzeile;
    }

    private void configureGrid() {
        grid.setSizeFull();

        // Der Name ist ein Link auf die Detailseite des Regals
        grid.addComponentColumn(regal -> new RouterLink(
                        regal.getName(),
                        RegalDetailView.class,
                        new RouteParameters("regalId", String.valueOf(regal.getId()))))
                .setHeader("Name")
                .setComparator(Regal::getName);

        grid.addColumn(regal -> regal.getBeschreibung() != null ? regal.getBeschreibung() : "")
                .setHeader("Beschreibung");

        // wie viele Bücher im Regal stehen
        grid.addColumn(regal -> regal.getEintraege().size())
                .setHeader("Bücher")
                .setSortable(true);

        grid.addColumn(regal -> regal.getErstelltAm().format(DATUM))
                .setHeader("Erstellt am")
                .setComparator(Regal::getErstelltAm);

        grid.addComponentColumn(regal -> {
            Button bearbeiten = new Button(VaadinIcon.EDIT.create(), event -> oeffneRegalDialog(regal));
            bearbeiten.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
            bearbeiten.setAriaLabel("Regal bearbeiten");
            bearbeiten.setTooltipText("Regal bearbeiten");

            Button loeschen = new Button(VaadinIcon.TRASH.create(), event -> oeffneLoeschenAbfrage(regal));
            loeschen.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR);
            loeschen.setAriaLabel("Regal löschen");
            loeschen.setTooltipText("Regal löschen");

            return new HorizontalLayout(bearbeiten, loeschen);
        }).setHeader("").setFlexGrow(0);

        grid.getColumns().forEach(spalte -> spalte.setAutoWidth(true));
    }

    //Daten laden

    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            List<Regal> regale = regalService.getRegale(user);
            grid.setItems(regale);
            anzahl.setText(regale.size() + (regale.size() == 1 ? " Regal" : " Regale"));
        });
    }

    //Neues Regal/ Regal bearbeiten

    // derselbe Dialog für beides: null = neues Regal, sonst wird das Regal bearbeitet
    private void oeffneRegalDialog(Regal regal) {
        boolean neu = regal == null;

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(neu ? "Neues Regal" : "Regal bearbeiten");

        TextField name = new TextField("Name");
        name.setRequiredIndicatorVisible(true);
        name.setMaxLength(100);
        name.setWidthFull();

        TextArea beschreibung = new TextArea("Beschreibung (optional)");
        beschreibung.setMaxLength(255);
        beschreibung.setWidthFull();

        if (!neu) {
            name.setValue(regal.getName());
            beschreibung.setValue(regal.getBeschreibung() != null ? regal.getBeschreibung() : "");
        }

        VerticalLayout inhalt = new VerticalLayout(name, beschreibung);
        inhalt.setPadding(false);
        dialog.add(inhalt);

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button speichern = new Button(neu ? "Anlegen" : "Speichern", event -> {
            authenticatedUser.get().ifPresent(user -> {
                try {
                    // leere Beschreibung als null speichern
                    String text = beschreibung.getValue().isBlank() ? null : beschreibung.getValue().trim();

                    if (neu) {
                        regalService.regalAnlegen(user, name.getValue(), text);
                    } else {
                        regalService.regalBearbeiten(user, regal.getId(), name.getValue(), text);
                    }

                    Notification erfolg = Notification.show(
                            neu ? "Regal angelegt." : "Regal gespeichert.", 3000, Notification.Position.BOTTOM_START);
                    erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    dialog.close();
                    updateList();
                } catch (IllegalStateException | IllegalArgumentException fehler) {
                    // Beide Fehler aus dem Service betreffen den Namen (leer oder doppelt)
                    name.setErrorMessage(fehler.getMessage());
                    name.setInvalid(true);
                }
            });
        });
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechen, speichern);
        dialog.open();
    }

    //Regal löschen

    private void oeffneLoeschenAbfrage(Regal regal) {
        Dialog abfrage = new Dialog();
        abfrage.setHeaderTitle("Regal löschen?");
        abfrage.add(new Paragraph("Das Regal „" + regal.getName()
                + "“ wird gelöscht. Die Bücher bleiben in deiner Bibliothek."));

        Button abbrechen = new Button("Abbrechen", event -> abfrage.close());

        Button bestaetigen = new Button("Löschen", event -> {
            authenticatedUser.get().ifPresent(user -> {
                try {
                    regalService.regalLoeschen(user, regal.getId());
                    Notification.show("Regal gelöscht.", 3000, Notification.Position.BOTTOM_START);
                    abfrage.close();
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
