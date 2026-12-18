package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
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
@StyleSheet("context://styles/konto/admin.css")
public class AdminView extends VerticalLayout {

    private final UserService userService;
    private final Long aktuelleUserId;
    private final Div userList = new Div();

    private List<User> alleNutzer = List.of();

    public AdminView(UserService userService,
                     AuthenticatedUser authenticatedUser) {
        this.userService = userService;
        this.aktuelleUserId = authenticatedUser.get()
                .map(User::getId)
                .orElse(null);

        addClassName("admin-view");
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

        userList.addClassName("nutzerliste");
        userList.setWidthFull();

        add(userList);
        expand(userList);

        aktualisiereNutzerliste();
    }

    private Div createUserCard(User user) {
        Div card = new Div();
        card.addClassName("nutzer-karte");

        String email = user.getEmail() == null ? "–" : user.getEmail();

        H4 name = new H4(email);
        name.addClassName("nutzer-email");

        Div kopf = new Div();
        kopf.addClassName("karten-kopf");
        kopf.add(name);

        boolean istAdmin = userService.istAdmin(user.getId());
        boolean istSelbst = user.getId() != null
                && user.getId().equals(aktuelleUserId);

        if (istAdmin) {
            Span adminBadge = new Span("Admin");
            adminBadge.addClassName("status-badge");
            kopf.add(adminBadge);
        }

        if (user.isGesperrt()) {
            Span badge = new Span("Gesperrt");
            badge.addClassName("status-badge");
            kopf.add(badge);
        }

        Div actions = new Div();
        actions.addClassName("karten-aktionen");

        Button ansehenButton = new Button(
                "Ansehen",
                event -> zeigeDetails(user)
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
        sperrButton.setEnabled(user.isGesperrt() || !istSelbst);

        Button adminButton = istAdmin
                ? new Button(
                "Adminrechte entziehen",
                event -> bestaetigeAdminEntzug(user))
                : new Button(
                "Zum Admin ernennen",
                event -> bestaetigeAdminErnennung(user));
        adminButton.setEnabled(!istAdmin || !istSelbst);

        Button loeschenButton = new Button(
                "Löschen",
                event -> bestaetigeLoeschen(user)
        );
        loeschenButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
        loeschenButton.setEnabled(!istSelbst);

        Button[] buttons = {
                ansehenButton,
                sperrButton,
                adminButton,
                loeschenButton
        };

        for (Button button : buttons) {
            button.setWidthFull();
            actions.add(button);
        }

        card.add(kopf, actions);
        return card;
    }

    private void filtereNutzer(String suchbegriff) {
        List<User> gefilterteNutzer = filtereListe(alleNutzer, suchbegriff);

        userList.removeAll();

        if (gefilterteNutzer.isEmpty()) {
            Paragraph keineTreffer = new Paragraph("Keine Nutzer gefunden.");
            keineTreffer.addClassName("keine-treffer");
            userList.add(keineTreffer);
            return;
        }

        gefilterteNutzer.stream()
                .map(this::createUserCard)
                .forEach(userList::add);
    }

    /**
     * Prueft, ob ein Nutzer zum Suchbegriff passt. Eine fehlende E-Mail
     * zaehlt nie als Treffer und darf keine Exception ausloesen.
     */
    static boolean passtZumFilter(User user, String filter) {
        String email = user.getEmail();
        return email != null && email.toLowerCase(Locale.ROOT).contains(filter);
    }

    /**
     * Filtert die uebergebene Liste. {@code null} wirkt wie ein leerer
     * Suchbegriff, damit die Liste ungefiltert bleibt.
     */
    static List<User> filtereListe(List<User> nutzer, String suchbegriff) {
        String filter = suchbegriff == null
                ? ""
                : suchbegriff.trim().toLowerCase(Locale.ROOT);

        return nutzer.stream()
                .filter(user -> passtZumFilter(user, filter))
                .toList();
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
                new Span("Rolle: " + (userService.istAdmin(geladenerUser.getId())
                        ? "Admin"
                        : "Nutzer")),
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
                userService.sperren(user.getId(), aktuelleUserId);
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Nutzer wurde gesperrt.");
            } catch (RuntimeException exception) {
                Notification.show(exception.getMessage());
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

    private void bestaetigeAdminErnennung(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Zum Admin ernennen?");

        String email = user.getEmail() == null
                ? "diesen Nutzer"
                : user.getEmail();

        dialog.add(
                "Soll der Nutzer „" + email
                        + "“ Administratorrechte erhalten? Er kann dann "
                        + "selbst Nutzer verwalten, sperren und löschen."
        );

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

        Button bestaetigen = new Button("Ernennen", event -> {
            try {
                userService.zumAdminErnennen(user.getId());
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Nutzer ist jetzt Admin.");
            } catch (RuntimeException exception) {
                Notification.show("Ernennung fehlgeschlagen.");
            }
        });
        bestaetigen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private void bestaetigeAdminEntzug(User user) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Adminrechte entziehen?");

        String email = user.getEmail() == null
                ? "diesem Nutzer"
                : user.getEmail();

        dialog.add(
                "Sollen „" + email + "“ die Adminrechte entzogen werden? "
                        + "Der Nutzer wird damit zum normalen Nutzer."
        );

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

        Button bestaetigen = new Button("Entziehen", event -> {
            try {
                userService.adminRechteEntziehen(
                        user.getId(), aktuelleUserId);
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Adminrechte wurden entzogen.");
            } catch (RuntimeException exception) {
                Notification.show(exception.getMessage());
            }
        });
        bestaetigen.addThemeVariants(ButtonVariant.LUMO_ERROR);

        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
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
                userService.delete(user.getId(), aktuelleUserId);
                dialog.close();
                aktualisiereNutzerliste();
                Notification.show("Nutzer wurde gelöscht.");
            } catch (RuntimeException exception) {
                Notification.show(exception.getMessage());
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
