package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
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
import com.vaadin.flow.data.binder.Binder;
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

    private final Div karten = new Div();
    private final Span anzahl = new Span();

    public RegalView(RegalService regalService, AuthenticatedUser authenticatedUser) {
        this.regalService = regalService;
        this.authenticatedUser = authenticatedUser;

        setWidthFull();
        karten.addClassName("karten-raster");

        add(createKopfzeile(), karten);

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
        kopfzeile.getStyle().set("flex-wrap", "wrap");
        return kopfzeile;
    }

    //Daten laden

    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            List<Regal> regale = regalService.getRegale(user);
            anzahl.setText(regale.size() + (regale.size() == 1 ? " Regal" : " Regale"));

            karten.removeAll();
            for (Regal regal : regale) {
                karten.add(erstelleKarte(regal));
            }
        });
    }

    private RegalKarte erstelleKarte(Regal regal) {
        RegalKarte karte = new RegalKarte(regal);
        int buecher = regal.getEintraege().size();
        karte.setInfo(buecher + (buecher == 1 ? " Buch" : " Bücher")
                + " · erstellt am " + regal.getErstelltAm().format(DATUM));

        Button bearbeiten = new Button(VaadinIcon.EDIT.create(), event -> oeffneRegalDialog(regal));
        bearbeiten.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        bearbeiten.setAriaLabel("Regal bearbeiten");
        bearbeiten.setTooltipText("Regal bearbeiten");

        Button loeschen = new Button(VaadinIcon.TRASH.create(), event -> oeffneLoeschenAbfrage(regal));
        loeschen.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON, ButtonVariant.LUMO_ERROR);
        loeschen.setAriaLabel("Regal löschen");
        loeschen.setTooltipText("Regal löschen");

        karte.addAktion(bearbeiten, loeschen);
        return karte;
    }

    //Neues Regal/ Regal bearbeiten

    private void oeffneRegalDialog(Regal regal) {
        // derselbe Dialog für beides: null = neues Regal, sonst wird das Regal bearbeitet
        boolean neu = regal == null;

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(neu ? "Neues Regal" : "Regal bearbeiten");

        TextField name = new TextField("Name");
        name.setMaxLength(100);
        name.setWidthFull();

        TextArea beschreibung = new TextArea("Beschreibung (optional)");
        beschreibung.setMaxLength(255);
        beschreibung.setWidthFull();

        // Formular-Objekt: hier schreibt der Binder die Eingaben rein, nicht direkt ins echte Regal
        Regal formular = new Regal();
        if (!neu) {
            formular.setName(regal.getName());
            formular.setBeschreibung(regal.getBeschreibung());
        }

        // Binder verbindet die Felder mit dem Formular-Objekt und prüft die Eingaben
        Binder<Regal> binder = new Binder<>(Regal.class);
        // asRequired = Pflichtfeld, withValidator = eigene Regel, bind = welcher Getter/Setter
        binder.forField(name)
                .asRequired("Das Regal braucht einen Namen.")
                .withValidator(text -> !text.isBlank(), "Der Name darf nicht nur aus Leerzeichen bestehen.")
                .withNullRepresentation("") // null aus der Datenbank wird im Feld als leerer Text angezeigt
                .bind(Regal::getName, Regal::setName);
        binder.forField(beschreibung)
                .withNullRepresentation("")
                .bind(Regal::getBeschreibung, Regal::setBeschreibung);
        binder.setBean(formular);

        VerticalLayout inhalt = new VerticalLayout(name, beschreibung);
        inhalt.setPadding(false);
        dialog.add(inhalt);

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button speichern = new Button(neu ? "Anlegen" : "Speichern", event -> {
            // prüft alle Felder, Fehler werden direkt rot am Feld angezeigt
            if (!binder.validate().isOk()) {
                return;
            }

            authenticatedUser.get().ifPresent(user -> {
                try {
                    // leere Beschreibung als null speichern
                    String text = formular.getBeschreibung();
                    if (text != null) {
                        text = text.isBlank() ? null : text.trim();
                    }

                    if (neu) {
                        regalService.regalAnlegen(user, formular.getName(), text);
                    } else {
                        regalService.regalBearbeiten(user, regal.getId(), formular.getName(), text);
                    }

                    Notification erfolg = Notification.show(
                            neu ? "Regal angelegt." : "Regal gespeichert.", 3000, Notification.Position.BOTTOM_START);
                    erfolg.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                    dialog.close();
                    updateList();
                } catch (IllegalStateException | IllegalArgumentException fehler) {
                    // doppelter Name kann nur der Service prüfen, weil er dafür in die Datenbank schauen muss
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
