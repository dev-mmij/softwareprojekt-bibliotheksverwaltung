package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.entity.Regal;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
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
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.data.binder.Binder;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

    private final Div karten = new Div();
    private final Span anzahl = new Span();
    private final Select<Sortierung> sortierung = new Select<>();

    // die zuletzt geladenen Einträge, damit man ohne neue Datenbankabfrage umsortieren kann
    private List<Bibliothekseintrag> eintraege = List.of();

    public BibliothekView(BibliothekService bibliothekService,
                          BuchService buchService,
                          RegalService regalService,
                          AuthenticatedUser authenticatedUser) {
        this.bibliothekService = bibliothekService;
        this.buchService = buchService;
        this.regalService = regalService;
        this.authenticatedUser = authenticatedUser;
        setWidthFull();
        karten.addClassName("karten-raster");
        add(createKopfzeile(), karten);
        updateList();
    }

    private HorizontalLayout createKopfzeile() {
        H2 titel = new H2("Alle Bücher");
        anzahl.getStyle().set("color", "var(--readly-text-sekundaer)");

        sortierung.setItems(Sortierung.values());
        sortierung.setItemLabelGenerator(Sortierung::getAnzeigename);
        sortierung.setValue(Sortierung.NEUESTE);
        sortierung.setWidth("12rem");
        // bei neuer Auswahl nur neu sortieren, nicht neu aus der Datenbank laden
        sortierung.addValueChangeListener(event -> zeigeKarten());
        // schiebt Auswahlfeld und Button nach rechts
        sortierung.getStyle().set("margin-left", "auto");

        Button hinzufuegen = new Button("Buch hinzufügen", VaadinIcon.PLUS.create());
        hinzufuegen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        hinzufuegen.addClickListener(event -> oeffneHinzufuegenDialog());

        HorizontalLayout kopfzeile = new HorizontalLayout(titel, anzahl, sortierung, hinzufuegen);
        kopfzeile.setWidthFull();
        kopfzeile.setAlignItems(FlexComponent.Alignment.CENTER);
        kopfzeile.getStyle().set("flex-wrap", "wrap");
        return kopfzeile;
    }
    // lädt aus der Datenbank, z.B. nach Hinzufügen oder Speichern
    private void updateList() {
        authenticatedUser.get().ifPresent(user -> {
            eintraege = bibliothekService.getBibliothek(user);
            anzahl.setText(eintraege.size() + (eintraege.size() == 1 ? " Buch" : " Bücher"));
            zeigeKarten();
        });
    }

    // zeigt die geladenen Einträge in der gewählten Reihenfolge an, ohne neue Datenbankabfrage
    private void zeigeKarten() {
        karten.removeAll();
        eintraege.stream()
                .sorted(vergleicher(sortierung.getValue()))
                .forEach(eintrag -> karten.add(erstelleKarte(eintrag)));
    }
    // baut die Karte für einen Eintrag, Status und Buttons kommen von hier
    private BuchKarte erstelleKarte(Bibliothekseintrag eintrag) {
        BuchKarte karte = new BuchKarte(eintrag.getBuch());
        karte.zeigeStatus(eintrag.getLesestatus());
        karte.setInfo("Hinzugefügt am " + eintrag.getHinzugefuegtAm().format(DATUM));

        Button verwalten = new Button(VaadinIcon.EDIT.create(), event -> oeffneVerwaltenDialog(eintrag));
        verwalten.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ICON);
        verwalten.setAriaLabel("Buch verwalten");
        verwalten.setTooltipText("Buch verwalten");
        karte.addAktion(verwalten);

        return karte;
    }

    private void oeffneHinzufuegenDialog() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buch zur Bibliothek hinzufügen");

        // Bücher die schon in der Bibliothek sind gar nicht erst anbieten
        // map/orElse: wenn eingeloggt die IDs laden, sonst eine leere Menge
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
        // nur bei "Gelesen" sichtbar (auch in der Vergangenheit möglich)
        DatePicker gelesenAm = new DatePicker("Gelesen am");
        gelesenAm.setLocale(Locale.GERMANY);
        gelesenAm.setMax(LocalDate.now());
        gelesenAm.setWidthFull();
        gelesenAm.setVisible(false);

        statusAuswahl.addValueChangeListener(event -> {
            boolean gelesen = event.getValue() == Lesestatus.GELESEN;
            gelesenAm.setVisible(gelesen);
            if (gelesen && gelesenAm.isEmpty()) {
                gelesenAm.setValue(LocalDate.now());
            }
        });

        // Formular-Objekt und Binder, wie beim Regal-Dialog
        Bibliothekseintrag formular = new Bibliothekseintrag();
        Binder<Bibliothekseintrag> binder = new Binder<>(Bibliothekseintrag.class);
        binder.forField(buchAuswahl)
                .asRequired("Bitte ein Buch auswählen.")
                .bind(Bibliothekseintrag::getBuch, Bibliothekseintrag::setBuch);
        binder.forField(statusAuswahl)
                .bind(Bibliothekseintrag::getLesestatus, Bibliothekseintrag::setLesestatus);
        binder.forField(gelesenAm)
                .withValidator(datum -> datum == null || !datum.isAfter(LocalDate.now()),
                        "Das Datum darf nicht in der Zukunft liegen.")
                .bind(Bibliothekseintrag::getBeendetAm, Bibliothekseintrag::setBeendetAm);
        binder.setBean(formular);

        VerticalLayout inhalt = new VerticalLayout(buchAuswahl, statusAuswahl, gelesenAm);
        inhalt.setPadding(false);
        dialog.add(inhalt);

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button speichern = new Button("Hinzufügen", event -> {
            if (!binder.validate().isOk()) { // prüft das Pflichtfeld, Fehler wird rot am Feld angezeigt
                return;
            }
            Buch buch = formular.getBuch();
            authenticatedUser.get().ifPresent(user -> {
                try {
                    bibliothekService.buchHinzufuegen(user, buch, formular.getLesestatus(), formular.getBeendetAm());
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
        // die Regale vorher anhaken in denen das Buch schon steht (Vergleich über die ID)
        regalAuswahl.setValue(alleRegale.stream().filter(regal -> regal.getEintraege().stream()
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

    // Möglichkeiten zum Sortieren der Karten
    // ohne private, damit der Test die Sortierung benutzen kann
    enum Sortierung {
        NEUESTE("Neueste zuerst"),
        AELTESTE("Älteste zuerst"),
        TITEL("Titel A–Z"),
        STATUS("Lesestatus");

        private final String anzeigename;

        Sortierung(String anzeigename) {
            this.anzeigename = anzeigename;
        }

        public String getAnzeigename() {
            return anzeigename;
        }
    }

    // passende Sortier-Regel zur Auswahl
    // static und package-private, damit die Sortierung ohne Oberfläche getestet werden kann
    static Comparator<Bibliothekseintrag> vergleicher(Sortierung auswahl) {
        return switch (auswahl) {
            case NEUESTE -> Comparator.comparing(Bibliothekseintrag::getHinzugefuegtAm).reversed(); // reversed() = Reihenfolge umdrehen, neueste zuerst
            case AELTESTE -> Comparator.comparing(Bibliothekseintrag::getHinzugefuegtAm);
            case TITEL -> Comparator.comparing((Bibliothekseintrag e) -> e.getBuch().getTitel(), String.CASE_INSENSITIVE_ORDER); // Groß- und Kleinschreibung egal
            case STATUS -> Comparator.comparing(Bibliothekseintrag::getLesestatus, // nullsLast = Bücher ohne Status ans Ende, sonst Fehler bei null
                    Comparator.nullsLast(Comparator.naturalOrder()));
        };
    }
}
