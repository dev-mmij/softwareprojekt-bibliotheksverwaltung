package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.service.AutorVerifizierungService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.List;

/**
 * Administrationsansicht zur Prüfung und Bearbeitung offener Autoren-Verifizierungsanträge.
 * Nur für Nutzerinnen und Nutzer mit der Rolle ADMIN zugänglich.
 * Ermöglicht das Freigeben oder Ablehnen eingegangener Anträge in einer Tabellenübersicht.
 * 
 * @author Marco Mijatovic
 */
@Route(value = "admin/autoren", layout = MainLayout.class)
@PageTitle("Autoren-Verifizierung")
@Menu(order = 904, icon = LineAwesomeIconUrl.USER_CHECK_SOLID)
@StyleSheet("./styles/katalog/admin-autoren.css")
@RolesAllowed("ADMIN")
public class AdminAutorenView extends Div {

    private final AutorVerifizierungService verifizierungService;
    private final Grid<User> grid = new Grid<>(User.class, false);
    private final Paragraph emptyHint = new Paragraph("Aktuell liegen keine offenen Verifizierungsanträge vor.");

    /**
     * Erstellt die View, baut das Layout inklusive Kopfbereich und Card auf,
     * konfiguriert das Grid und lädt initial die offenen Anträge.
     */
    public AdminAutorenView(AutorVerifizierungService verifizierungService) {
        this.verifizierungService = verifizierungService;

        addClassName("admin-autoren-view");

        Div container = new Div();
        container.addClassName("admin-autoren-container");

        H1 title = new H1("Autoren-Verifizierungen");
        title.addClassName("admin-autoren-title");

        Paragraph subtitle = new Paragraph("Prüfe eingehende Anträge und schalte Nutzerinnen und Nutzer als verifizierte Autoren frei.");
        subtitle.addClassName("admin-autoren-subtitle");

        Div headerBlock = new Div(title, subtitle);

        Div card = new Div();
        card.addClassName("admin-autoren-card");

        configureGrid();
        card.add(emptyHint, grid);

        container.add(headerBlock, card);
        add(container);

        refreshGrid();
    }

    /**
     * Konfiguriert die Spalten des Grids für die offenen Anträge
     * (Anzeigename, E-Mail, beantragter Autorenname, Begründung)
     * sowie die Aktionsspalte mit Buttons zum Freigeben und Ablehnen.
     */
    private void configureGrid() {
        grid.addColumn(u -> u.getProfil() != null
                        && u.getProfil().getAnzeigename() != null
                        ? u.getProfil().getAnzeigename() : "-")
                .setHeader("Anzeigename").setAutoWidth(true);
        grid.addColumn(u -> u.getEmail() != null ? u.getEmail() : "-").setHeader("E-Mail").setAutoWidth(true);
        grid.addColumn(User::getAutorAntragName).setHeader("Beantragter Autorenname").setAutoWidth(true);
        grid.addColumn(u -> u.getAutorAntragBegruendung() != null && !u.getAutorAntragBegruendung().isBlank()
                ? u.getAutorAntragBegruendung() : "-").setHeader("Begründung / Nachweis").setFlexGrow(1);

        // Aktionsspalte mit Freigeben- und Ablehnen-Button pro Zeile
        grid.addComponentColumn(user -> {
            Button freigebenBtn = new Button("Freigeben", e -> {
                verifizierungService.antragFreigeben(user.getId());
                Notification.show(user.getAutorAntragName() + " wurde als Autor/in freigeschaltet.",
                                3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                refreshGrid();
            });
            freigebenBtn.addClassName("admin-approve-btn");

            Button ablehnenBtn = new Button("Ablehnen", e -> {
                verifizierungService.antragAblehnen(user.getId());
                Notification.show("Antrag von "
                                        + (user.getProfil() != null
                                        && user.getProfil().getAnzeigename() != null
                                        ? user.getProfil().getAnzeigename()
                                        : "Nutzer")
                                        + " wurde abgelehnt.",
                                3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
                refreshGrid();
            });
            ablehnenBtn.addClassName("admin-reject-btn");

            return new HorizontalLayout(freigebenBtn, ablehnenBtn);
        }).setHeader("Aktion").setAutoWidth(true);
    }

    /**
     * Lädt die offenen Verifizierungsanträge neu und schaltet
     * je nach Ergebnis zwischen dem Leer-Hinweis und dem Grid um.
     */
    private void refreshGrid() {
        List<User> antraege = verifizierungService.findOffeneAntraege();
        boolean hatAntraege = !antraege.isEmpty();
        emptyHint.setVisible(!hatAntraege);
        grid.setVisible(hatAntraege);
        grid.setItems(antraege);
    }
}
