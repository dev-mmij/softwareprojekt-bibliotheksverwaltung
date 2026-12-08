package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Route(value = "admin/nutzer", layout = MainLayout.class)
@PageTitle("Nutzerverwaltung")
@Menu(title = "Nutzerverwaltung", order = 950, icon = LineAwesomeIconUrl.USER_COG_SOLID)
@RolesAllowed("ADMIN")
public class AdminView extends VerticalLayout {

    private final UserService userService;
    private final Grid<User> grid = new Grid<>(User.class, false);

    public AdminView(UserService userService) {
        this.userService = userService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H3("Nutzerverwaltung"));

        grid.addColumn(User::getUsername)
                .setHeader("Benutzername")
                .setAutoWidth(true);

        grid.addColumn(User::getEmail)
                .setHeader("E-Mail")
                .setAutoWidth(true);

        grid.addColumn(user -> {
            Instant gesperrtBis = user.getGesperrtBis();
            if (gesperrtBis == null || !user.istAktuellGesperrt()) {
                return "Nicht gesperrt";
            }
            return "Gesperrt bis " + gesperrtBis;
        }).setHeader("Timeout").setAutoWidth(true);

        grid.addComponentColumn(this::createActions)
                .setHeader("Aktionen")
                .setAutoWidth(true);

        grid.setSizeFull();
        add(grid);

        aktualisiereNutzerliste();
    }

    private HorizontalLayout createActions(User user) {
        Button ansehenButton = new Button("Ansehen", event -> zeigeDetails(user));

        Button timeoutButton = new Button(
                user.istAktuellGesperrt() ? "Timeout aufheben" : "Timeout setzen",
                event -> {
                    if (user.istAktuellGesperrt()) {
                        timeoutAufheben(user);
                    } else {
                        zeigeTimeoutDialog(user);
                    }
                }
        );

        Button passwortButton = new Button(
                "Passwort zurücksetzen",
                event -> bestaetigePasswortReset(user)
        );

        Button loeschenButton = new Button(
                "Löschen",
                event -> bestaetigeLoeschen(user)
        );

        return new HorizontalLayout(
                ansehenButton, timeoutButton, passwortButton, loeschenButton
        );
    }

    private void zeigeDetails(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzerdetails");

        VerticalLayout inhalt = new VerticalLayout(
                new com.vaadin.flow.component.html.Span(
                        "Benutzername: " + user.getUsername()
                ),
                new com.vaadin.flow.component.html.Span(
                        "E-Mail: " + (user.getEmail() == null ? "–" : user.getEmail())
                ),
                new com.vaadin.flow.component.html.Span(
                        "Timeout bis: " + (user.getGesperrtBis() == null
                                ? "Kein Timeout"
                                : user.getGesperrtBis())
                )
        );

        Button schliessen = new Button("Schließen", event -> dialog.close());
        dialog.add(inhalt);
        dialog.getFooter().add(schliessen);
        dialog.open();
    }

    private void bestaetigePasswortReset(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Passwort zurücksetzen?");

        dialog.add("Für „" + user.getUsername()
                + "“ soll ein Passwort-Reset ausgelöst werden.");

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());

        Button bestaetigen = new Button("Reset auslösen", event -> {
            try {
                userService.passwortZuruecksetzen(user.getId());
                dialog.close();
                Notification.show("Passwort-Reset wurde ausgelöst.");
            } catch (RuntimeException exception) {
                Notification.show("Passwort-Reset konnte nicht ausgelöst werden.");
            }
        });

        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private void zeigeTimeoutDialog(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzer timeouten");

        DatePicker datumPicker = new DatePicker("Gesperrt bis");
        datumPicker.setMin(LocalDate.now().plusDays(1));

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());
        Button bestaetigen = new Button("Timeout setzen", event -> {
            LocalDate datum = datumPicker.getValue();

            if (datum == null) {
                Notification.show("Bitte ein Datum auswählen.");
                return;
            }

            Instant bis = datum.plusDays(1)
                    .atStartOfDay(ZoneId.systemDefault())
                    .toInstant();

            try {
                userService.timeout(user.getId(), bis);
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Timeout wurde gesetzt.");
            } catch (RuntimeException exception) {
                Notification.show("Timeout konnte nicht gesetzt werden.");
            }
        });

        dialog.add(datumPicker);
        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private void timeoutAufheben(User user) {
        try {
            userService.timeoutAufheben(user.getId());
            aktualisiereNutzerliste();
            Notification.show("Timeout wurde aufgehoben.");
        } catch (RuntimeException exception) {
            Notification.show("Timeout konnte nicht aufgehoben werden.");
        }
    }

    private void bestaetigeLoeschen(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzer löschen?");

        dialog.add("Soll der Nutzer „" + user.getUsername() + "“ wirklich gelöscht werden?");

        Button abbrechen = new Button("Abbrechen", event -> dialog.close());
        Button loeschen = new Button("Löschen", event -> {
            try {
                userService.delete(user.getId());
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Nutzer wurde gelöscht.");
            } catch (RuntimeException exception) {
                Notification.show("Nutzer konnte nicht gelöscht werden.");
            }
        });

        dialog.getFooter().add(abbrechen, loeschen);
        dialog.open();
    }

    private void aktualisiereNutzerliste() {
        grid.setItems(userService.list(
                org.springframework.data.domain.Pageable.unpaged()
        ).getContent());
    }
}
