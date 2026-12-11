package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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

import java.util.List;
import java.util.Locale;

@Route(value = "admin/nutzer", layout = MainLayout.class)
@PageTitle("Nutzerverwaltung")
@Menu(
        title = "Nutzerverwaltung",
        order = 950,
        icon = LineAwesomeIconUrl.USER_COG_SOLID
)
@RolesAllowed("ADMIN")
public class AdminView extends VerticalLayout {

    private static final String BURGUNDER = "#812f3b";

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
        suche.addValueChangeListener(
                event -> filtereNutzer(event.getValue())
        );

        add(suche);

        userList.setWidthFull();
        userList.getStyle()
                .set("display", "grid")
                .set(
                        "grid-template-columns",
                        "repeat(auto-fit, minmax(min(100%, 320px), 1fr))"
                )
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

        H4 name = new H4(email);
        name.getStyle()
                .set("margin", "0 0 0.5rem")
                .set("overflow-wrap", "anywhere");

        Div kopf = new Div(name);

        if (user.isGesperrt()) {
            Span badge = new Span("Gesperrt");
            badge.getStyle()
                    .set("display", "inline-block")
                    .set("font-size", "11px")
                    .set("padding", "2px 8px")
                    .set("border-radius", "999px")
                    .set("background", "#f3d9dc")
                    .set("color", BURGUNDER)
                    .set("margin-bottom", "0.5rem");

            kopf.add(badge);
        }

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

        Button passwortButton = new Button(
                "Passwort zurücksetzen",
                event -> bestaetigePasswortReset(user)
        );

        Button sperrButton = new Button(
                user.isGesperrt() ? "Entsperren" : "Sperren",
                event -> {
                    if (user.isGesperrt()) {
                        entsperre(user);
                    } else {
                        bestaetigeSperren(user);
                    }
                }
        );

        Button loeschenButton = new Button(
                "Löschen",
                event -> bestaetigeLoeschen(user)
        );
        loeschenButton.addThemeVariants(ButtonVariant.LUMO_ERROR);

        Button[] buttons = {
                ansehenButton,
                passwortButton,
                sperrButton,
                loeschenButton
        };

        for (Button button : buttons) {
            button.setWidthFull();
            button.getStyle().set("margin", "0");
            actions.add(button);
        }

        card.add(kopf, actions);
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
        User geladenerUser = userService.get(user.getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Nutzer nicht gefunden"));

        Profil profil = geladenerUser.getProfil();

        String vorname = profil == null || profil.getVorname() == null
                ? "–"
                : profil.getVorname();

        String nachname = profil == null || profil.getNachname() == null
                ? "–"
                : profil.getNachname();

        String anzeigename = profil == null || profil.getAnzeigename() == null
                ? "–"
                : profil.getAnzeigename();

        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzerdetails");

        VerticalLayout inhalt = new VerticalLayout(
                new Span("E-Mail: " + (geladenerUser.getEmail() == null
                        ? "–"
                        : geladenerUser.getEmail())),
                new Span("Vorname: " + vorname),
                new Span("Nachname: " + nachname),
                new Span("Anzeigename: " + anzeigename),
                new Span("Status: " + (geladenerUser.isGesperrt()
                        ? "Gesperrt"
                        : "Aktiv"))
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

        String email = user.getEmail() == null
                ? "dieser Nutzer"
                : user.getEmail();

        dialog.add(
                "Für „" + email
                        + "“ soll ein Passwort-Reset ausgelöst werden."
        );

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
                Notification.show(
                        "Passwort-Reset konnte nicht ausgelöst werden."
                );
            }
        });

        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private void bestaetigeSperren(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzer sperren?");

        String email = user.getEmail() == null
                ? "diesen Nutzer"
                : user.getEmail();

        dialog.add(
                "Soll der Nutzer „" + email
                        + "“ für die Anmeldung gesperrt werden? Die Sperre "
                        + "bleibt bestehen, bis sie manuell aufgehoben wird."
        );

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

        Button bestaetigen = new Button("Sperren", event -> {
            try {
                userService.sperren(user.getId());
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Nutzer wurde gesperrt.");
            } catch (RuntimeException exception) {
                Notification.show("Nutzer konnte nicht gesperrt werden.");
            }
        });
        bestaetigen.addThemeVariants(ButtonVariant.LUMO_ERROR);

        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private void entsperre(User user) {
        try {
            userService.entsperren(user.getId());
            aktualisiereNutzerliste();
            Notification.show("Sperre wurde aufgehoben.");
        } catch (RuntimeException exception) {
            Notification.show("Sperre konnte nicht aufgehoben werden.");
        }
    }

    private void bestaetigeLoeschen(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Nutzer löschen?");

        String email = user.getEmail() == null
                ? "diesen Nutzer"
                : user.getEmail();

        dialog.add(
                "Soll der Nutzer „" + email
                        + "“ wirklich gelöscht werden?"
        );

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
        loeschen.addThemeVariants(ButtonVariant.LUMO_ERROR);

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
