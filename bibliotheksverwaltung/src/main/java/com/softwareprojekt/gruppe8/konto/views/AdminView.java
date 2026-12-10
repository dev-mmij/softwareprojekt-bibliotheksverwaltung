package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

@Route(value = "admin/nutzer", layout = MainLayout.class)
@PageTitle("Nutzerverwaltung")
@Menu(title = "Nutzerverwaltung", order = 950, icon = LineAwesomeIconUrl.USER_COG_SOLID)
@RolesAllowed("ADMIN")
public class AdminView extends VerticalLayout {

    private final UserService userService;
    private final Div userList = new Div();

    private List<User> alleNutzer = List.of();

    public AdminView(UserService userService) {
        this.userService = userService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);

        add(new H3("Nutzerverwaltung"));

        TextField suche = new TextField();
        suche.setPlaceholder("Nach E-Mail suchen");
        suche.setClearButtonVisible(true);
        suche.setWidthFull();
        suche.setMaxWidth("500px");
        suche.setValueChangeMode(ValueChangeMode.EAGER);
        suche.addValueChangeListener(event -> filtereNutzer(event.getValue()));

        add(suche);

        userList.setWidthFull();
        userList.getStyle()
                .set("display", "grid")
                .set("grid-template-columns", "repeat(auto-fit, minmax(min(100%, 320px), 1fr))")
                .set("gap", "1rem");

        add(userList);
        expand(userList);

        aktualisiereNutzerliste();
    }

    private Div createUserCard(User user) {
        Div card = new Div();
        card.getStyle()
                .set("box-sizing", "border-box")
                .set("min-width", "0")
                .set("padding", "1rem")
                .set("border", "1px solid var(--lumo-contrast-20pct)")
                .set("border-radius", "var(--lumo-border-radius-m)")
                .set("background", "var(--lumo-base-color)");

        String email = user.getEmail() == null ? "–" : user.getEmail();
        Instant gesperrtBis = user.getGesperrtBis();

        String timeout = gesperrtBis == null || !user.istAktuellGesperrt()
                ? "Nicht gesperrt"
                : "Gesperrt bis " + gesperrtBis;

        H4 name = new H4(email);
        name.getStyle()
                .set("margin", "0 0 0.5rem")
                .set("overflow-wrap", "anywhere");

        Paragraph timeoutText = new Paragraph(timeout);
        timeoutText.getStyle().set("margin", "0 0 1rem");

        Div actions = new Div();
        actions.getStyle()
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "0.5rem")
                .set("width", "100%");

        Button ansehenButton = new Button(
                "Ansehen",
                event -> zeigeDetails(user)
        );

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

        Button[] buttons = {
                ansehenButton,
                timeoutButton,
                passwortButton,
                loeschenButton
        };

        for (Button button : buttons) {
            button.setWidthFull();
            button.getStyle().set("margin", "0");
            actions.add(button);
        }

        card.add(name, timeoutText, actions);
        return card;
    }

    private void filtereNutzer(String suchbegriff) {
        String filter = suchbegriff == null
                ? ""
                : suchbegriff.trim().toLowerCase(Locale.ROOT);

        List<User> gefilterteNutzer = alleNutzer.stream()
                .filter(user -> {
                    String email = user.getEmail();
                    return email != null
                            && email.toLowerCase(Locale.ROOT).contains(filter);
                })
                .toList();

        userList.removeAll();

        if (gefilterteNutzer.isEmpty()) {
            Paragraph keineTreffer = new Paragraph("Keine Nutzer gefunden.");
            keineTreffer.getStyle().set("grid-column", "1 / -1");
            userList.add(keineTreffer);
            return;
        }

        gefilterteNutzer.stream()
                .map(this::createUserCard)
                .forEach(userList::add);
    }

    private void zeigeDetails(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzerdetails");

        VerticalLayout inhalt = new VerticalLayout(
                new Span(
                        "E-Mail: "
                                + (user.getEmail() == null ? "–" : user.getEmail())
                ),
                new Span(
                        "Timeout bis: "
                                + (user.getGesperrtBis() == null
                                ? "Kein Timeout"
                                : user.getGesperrtBis())
                )
        );

        Button schliessen = new Button(
                "Schließen",
                event -> dialog.close()
        );

        dialog.add(inhalt);
        dialog.getFooter().add(schliessen);
        dialog.open();
    }

    private void bestaetigePasswortReset(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Passwort zurücksetzen?");

        String email = user.getEmail() == null ? "dieser Nutzer" : user.getEmail();
        dialog.add("Für „" + email + "“ soll ein Passwort-Reset ausgelöst werden.");

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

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

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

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

        String email = user.getEmail() == null ? "diesen Nutzer" : user.getEmail();
        dialog.add("Soll der Nutzer „" + email + "“ wirklich gelöscht werden?");

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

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
        alleNutzer = userService.list(
                org.springframework.data.domain.Pageable.unpaged()
        ).getContent();

        filtereNutzer("");
    }
}

