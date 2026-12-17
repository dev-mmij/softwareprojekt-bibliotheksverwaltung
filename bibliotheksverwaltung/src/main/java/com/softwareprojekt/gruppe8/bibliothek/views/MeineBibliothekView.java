package com.softwareprojekt.gruppe8.bibliothek.views;

import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.service.RegalService;
import com.softwareprojekt.gruppe8.bibliothek.service.WunschlisteService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AccessAnnotationChecker;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.List;

@PageTitle("Meine Bibliothek")
@Route(value = "meine-bibliothek", layout = MainLayout.class)
@Menu(title = "Meine Bibliothek", order = 200, icon = LineAwesomeIconUrl.BOOKMARK)
@StyleSheet("styles/bibliothek/bibliothek.css")
@PermitAll
public class MeineBibliothekView extends VerticalLayout implements BeforeEnterObserver {

    private final BibliothekService bibliothekService;
    private final BuchService buchService;
    private final RegalService regalService;
    private final WunschlisteService wunschlisteService;
    private final AuthenticatedUser authenticatedUser;

    private final Tab alleTab = new Tab("Alle Bücher");
    private final Tab regaleTab = new Tab("Regale");
    private final Tab readlistTab = new Tab("Readlist");
    private final Tab wunschlisteTab = new Tab("Wunschliste");
    private final Tabs tabs = new Tabs(alleTab, regaleTab, readlistTab, wunschlisteTab);

    private final VerticalLayout inhalt = new VerticalLayout();

    public MeineBibliothekView(BibliothekService bibliothekService, BuchService buchService, RegalService regalService,
                               WunschlisteService wunschlisteService, AuthenticatedUser authenticatedUser,
                               AccessAnnotationChecker accessChecker) {
        this.bibliothekService = bibliothekService;
        this.buchService = buchService;
        this.regalService = regalService;
        this.wunschlisteService = wunschlisteService;
        this.authenticatedUser = authenticatedUser;

        setWidthFull();
        addClassName("bibliothek-seite"); // zentriert mit maximaler Breite, steht in bibliothek.css

        H1 titel = new H1("Meine Bibliothek");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", "var(--readly-text)");

        tabs.setWidthFull();
        inhalt.setWidthFull();
        inhalt.setPadding(false);

        add(titel, tabs, inhalt);

        // runder Plus-Button unten rechts in allen Tabs: führt zu "Buch erstellen" (Katalog, von Marco)
        Button buchErstellen = new Button(VaadinIcon.PLUS.create(),
                event -> getUI().ifPresent(ui -> ui.navigate("buch-hochladen")));
        buchErstellen.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ICON);
        buchErstellen.addClassName("buch-erstellen-button");
        buchErstellen.setTooltipText("Neues Buch erstellen");
        buchErstellen.setAriaLabel("Neues Buch erstellen");

        // Button nur zeigen, wenn der Benutzer die Seite "Buch erstellen" öffnen darf
        // (wer das darf, wird mit @RolesAllowed in der View BuchHochladenView festgelegt: Admins und Autoren)
        boolean darfErstellen = RouteConfiguration.forApplicationScope()
                .getRoute("buch-hochladen")
                .map(accessChecker::hasAccess)
                .orElse(false);
        buchErstellen.setVisible(darfErstellen);
        add(buchErstellen);

        tabs.addSelectedChangeListener(event -> ladeAktivenTab()); // bei jedem Tab-Wechsel den passenden Inhalt laden
    }

    //Welcher Tab beim Aufruf?
    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        List<String> parameter = event.getLocation().getQueryParameters()
                .getParameters().getOrDefault("tab", List.of());
        String gewuenscht = parameter.isEmpty() ? "" : parameter.get(0);

        Tab ziel = switch (gewuenscht) {
            case "readlist" -> readlistTab;
            case "regale" -> regaleTab;
            case "wunschliste" -> wunschlisteTab;
            default -> alleTab;
        };

        if (tabs.getSelectedTab() == ziel) {
            ladeAktivenTab();               // Tab ist schon gewählt = selbst laden
        } else {
            tabs.setSelectedTab(ziel);      // löst den Listener aus = der lädt
        }
    }

    //Inhalt des ausgewählten Tabs laden
    private void ladeAktivenTab() {
        // alten Inhalt weg und die Seite neu erstellen, dann sind die Daten immer aktuell
        inhalt.removeAll();

        Tab aktiv = tabs.getSelectedTab();
        VerticalLayout seite;

        if (aktiv == readlistTab) {
            seite = new ReadlistView(bibliothekService, authenticatedUser);
        } else if (aktiv == regaleTab) {
            seite = new RegalView(regalService, authenticatedUser);
        } else if (aktiv == wunschlisteTab) {
            seite = new WunschlisteView(wunschlisteService, bibliothekService, buchService, authenticatedUser);
        } else {
            seite = new BibliothekView(bibliothekService, buchService, regalService, authenticatedUser);
        }

        seite.setPadding(false);
        inhalt.add(seite);
    }
}
