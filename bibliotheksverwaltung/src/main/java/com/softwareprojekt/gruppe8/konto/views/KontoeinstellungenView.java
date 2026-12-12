package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.KontoeinstellungenService;
import com.softwareprojekt.gruppe8.konto.service.PasswortResetService;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.Optional;

@Route(value = "konto-einstellungen", layout = MainLayout.class)
@PermitAll
@StyleSheet("context://styles/konto/konto-einstellungen.css")
public class KontoeinstellungenView extends VerticalLayout {

    private final AuthenticatedUser authenticatedUser;
    private final KontoeinstellungenService einstellungenService;
    private final PasswortResetService resetService;
    private final UserService userService;

    private final EmailField neueEmailField =
            new EmailField("Neue E-Mail-Adresse");
    private final EmailField aktuelleEmailField =
            new EmailField("Aktuelle E-Mail-Adresse");

    private final Div aktuelleEmailAnzeige = new Div();

    private final TextField resetCodeField =
            new TextField("E-Mail-Code");
    private final PasswordField neuesPasswortField =
            new PasswordField("Neues Passwort");
    private final PasswordField wiederholtesPasswortField =
            new PasswordField("Neues Passwort wiederholen");

    private final Button emailSpeichernButton =
            new Button("Neue E-Mail speichern");
    private final Button codeSendenButton =
            new Button("Code an meine E-Mail senden");
    private final Button codePruefenButton =
            new Button("Code bestätigen");
    private final Button passwortSpeichernButton =
            new Button("Passwort ändern");
    private final Button kontoLoeschenButton =
            new Button("Konto löschen");

    public KontoeinstellungenView(
            AuthenticatedUser authenticatedUser,
            KontoeinstellungenService einstellungenService,
            PasswortResetService resetService,
            UserService userService
    ) {
        this.authenticatedUser = authenticatedUser;
        this.einstellungenService = einstellungenService;
        this.resetService = resetService;
        this.userService = userService;

        addClassName("konto-einstellungen-view");
        setWidthFull();
        setPadding(false);
        setSpacing(true);
        setDefaultHorizontalComponentAlignment(
                FlexComponent.Alignment.STRETCH
        );

        configureFields();

        add(createHeader(), createInhalt());
    }

    /**
     * Fasst Karten und Hinweis in einem eigenen, zentrierten Block zusammen.
     * Die Überschrift bleibt davon unberührt und beginnt am linken Rand.
     *
     * @return zentrierter Inhaltsbereich
     */
    private Component createInhalt() {
        VerticalLayout inhalt = new VerticalLayout(
                createEmailCard(),
                createPasswordCard(),
                createPrivacyNote()
        );
        inhalt.addClassName("inhalt");
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);
        inhalt.setAlignItems(FlexComponent.Alignment.STRETCH);
        inhalt.setDefaultHorizontalComponentAlignment(
                FlexComponent.Alignment.STRETCH
        );
        return inhalt;
    }

    private void configureFields() {
        aktuelleEmailField.setWidthFull();
        aktuelleEmailField.setReadOnly(true);
        aktuelleEmailField.setValue(getCurrentEmail());

        neueEmailField.setWidthFull();
        neueEmailField.setPlaceholder("z. B. name@beispiel.de");
        neueEmailField.getElement().setAttribute("autocomplete", "email");

        resetCodeField.setWidthFull();
        resetCodeField.setMaxLength(6);
        resetCodeField.setAllowedCharPattern("[0-9]");
        resetCodeField.setPlaceholder("6-stelligen Code eingeben");
        resetCodeField.setVisible(false);

        neuesPasswortField.setWidthFull();
        neuesPasswortField.setRevealButtonVisible(true);
        neuesPasswortField.setHelperText(
                "Mindestens "
                        + PasswortResetService.MIN_PASSWORT_LAENGE
                        + " Zeichen"
        );
        neuesPasswortField.getElement()
                .setAttribute("autocomplete", "new-password");
        neuesPasswortField.setVisible(false);

        wiederholtesPasswortField.setWidthFull();
        wiederholtesPasswortField.setRevealButtonVisible(true);
        wiederholtesPasswortField.getElement()
                .setAttribute("autocomplete", "new-password");
        wiederholtesPasswortField.setVisible(false);

        codeSendenButton.setWidthFull();
        codeSendenButton.addClassName("button-rand");
        codeSendenButton.addClickListener(event -> codeAnfordern());

        emailSpeichernButton.setWidthFull();
        emailSpeichernButton.addClassName("button-primaer");
        emailSpeichernButton.addClickListener(event -> changeEmail());

        codePruefenButton.setVisible(false);
        codePruefenButton.setWidthFull();
        codePruefenButton.addClassName("button-primaer");
        codePruefenButton.addClickListener(event -> codeBestaetigen());

        passwortSpeichernButton.setVisible(false);
        passwortSpeichernButton.setWidthFull();
        passwortSpeichernButton.addClassName("button-primaer");
        passwortSpeichernButton.addClickListener(event -> changePassword());

        kontoLoeschenButton.setWidthFull();
        kontoLoeschenButton.addThemeVariants(ButtonVariant.LUMO_ERROR);
        kontoLoeschenButton.addClickListener(
                event -> bestaetigeKontoLoeschen()
        );

        styleReadonlyValue();
    }

    private Component createHeader() {
        H1 title = new H1("Konto & Einstellungen");
        title.addClassName("seitentitel");

        Paragraph subtitle = new Paragraph(
                "Verwalte deine E-Mail-Adresse, dein Passwort und dein Readly-Konto."
        );
        subtitle.addClassName("seitenuntertitel");

        VerticalLayout header = new VerticalLayout(title, subtitle);
        header.addClassName("kopfbereich");
        header.setWidthFull();
        header.setPadding(false);
        header.setSpacing(false);
        header.setAlignItems(FlexComponent.Alignment.START);
        return header;
    }

    private Component createEmailCard() {
        VerticalLayout card = new VerticalLayout(
                createSectionTitle("E-Mail-Adresse"),
                createCurrentEmailBlock(),
                createDivider("Neue E-Mail-Adresse"),
                neueEmailField,
                emailSpeichernButton,
                kontoLoeschenButton
        );
        styleCard(card);
        return card;
    }

    private Component createCurrentEmailBlock() {
        Span label = new Span("Aktuell hinterlegt");
        label.addClassName("abschnitt-label");

        VerticalLayout block = new VerticalLayout(label, aktuelleEmailAnzeige);
        block.setPadding(false);
        block.setSpacing(false);
        block.setWidthFull();
        block.setAlignItems(FlexComponent.Alignment.STRETCH);
        return block;
    }

    private Component createPasswordCard() {
        Paragraph hint = new Paragraph(
                "Lass dir einen Code an deine hinterlegte E-Mail-Adresse schicken. "
                        + "Nach der Bestätigung kannst du ein neues Passwort festlegen."
        );
        hint.addClassName("hinweis-text");

        VerticalLayout card = new VerticalLayout(
                createSectionTitle("Passwort ändern"),
                hint,
                codeSendenButton,
                resetCodeField,
                codePruefenButton,
                neuesPasswortField,
                wiederholtesPasswortField,
                passwortSpeichernButton
        );
        styleCard(card);
        return card;
    }

    private Component createPrivacyNote() {
        Span lockIcon = new Span();
        lockIcon.add(VaadinIcon.LOCK.create());
        lockIcon.addClassName("konto-text-sekundaer");

        Span noteText =
                new Span("Deine Anmeldedaten sind nur für dich sichtbar.");
        noteText.addClassName("datenschutz-hinweis");

        HorizontalLayout note = new HorizontalLayout(lockIcon, noteText);
        note.addClassName("datenschutz-hinweis");
        note.setAlignItems(FlexComponent.Alignment.CENTER);
        note.setSpacing(true);
        note.setPadding(false);
        return note;
    }

    private void changeEmail() {
        if (neueEmailField.isEmpty() || neueEmailField.isInvalid()) {
            Notification.show("Bitte gib eine gültige neue E-Mail-Adresse ein.");
            return;
        }

        Optional<User> currentUser = authenticatedUser.get();
        if (currentUser.isEmpty()) {
            Notification.show("Dein Benutzerkonto wurde nicht gefunden.");
            return;
        }

        String aktuelleEmail = currentUser.get().getEmail();
        if (aktuelleEmail == null || aktuelleEmail.isBlank()) {
            Notification.show("Für dein Benutzerkonto ist keine E-Mail hinterlegt.");
            return;
        }

        try {
            einstellungenService.emailAendern(
                    aktuelleEmail,
                    neueEmailField.getValue()
            );

            Notification.show("E-Mail geändert. Bitte melde dich erneut an.");
            authenticatedUser.logout();
            getUI().ifPresent(ui -> ui.navigate("login"));
        } catch (IllegalArgumentException | IllegalStateException e) {
            Notification.show(e.getMessage());
        } catch (RuntimeException e) {
            Notification.show("Die E-Mail-Adresse konnte nicht geändert werden.");
        }
    }

    private void codeAnfordern() {
        String email = getCurrentEmail();

        if (email == null || email.isBlank()) {
            Notification.show("Für dein Benutzerkonto ist keine E-Mail hinterlegt.");
            return;
        }

        try {
            resetService.codeAnfordern(email);
            Notification.show(
                    "Falls ein Konto existiert, wurde ein Code gesendet."
            );
            resetCodeField.setVisible(true);
            codePruefenButton.setVisible(true);
        } catch (RuntimeException e) {
            Notification.show("Der Code konnte nicht gesendet werden.");
        }
    }

    private void codeBestaetigen() {
        String email = getCurrentEmail();

        if (email == null || email.isBlank()) {
            Notification.show("Für dein Benutzerkonto ist keine E-Mail hinterlegt.");
            return;
        }

        if (resetCodeField.isEmpty()
                || resetCodeField.getValue().length() != 6) {
            resetCodeField.setErrorMessage("Bitte gib den 6-stelligen Code ein.");
            resetCodeField.setInvalid(true);
            return;
        }

        boolean gueltig = resetService.codePruefen(
                email,
                resetCodeField.getValue()
        );

        if (!gueltig) {
            resetCodeField.setErrorMessage("Der Code ist falsch oder abgelaufen.");
            resetCodeField.setInvalid(true);
            return;
        }

        resetCodeField.setInvalid(false);
        neuesPasswortField.setVisible(true);
        wiederholtesPasswortField.setVisible(true);
        passwortSpeichernButton.setVisible(true);
    }

    private void changePassword() {
        if (neuesPasswortField.isEmpty()
                || wiederholtesPasswortField.isEmpty()) {
            Notification.show("Bitte fülle beide Passwortfelder aus.");
            return;
        }

        if (neuesPasswortField.getValue().length()
                < PasswortResetService.MIN_PASSWORT_LAENGE) {
            neuesPasswortField.setErrorMessage(
                    "Das Passwort muss mindestens "
                            + PasswortResetService.MIN_PASSWORT_LAENGE
                            + " Zeichen haben."
            );
            neuesPasswortField.setInvalid(true);
            return;
        }

        if (!neuesPasswortField.getValue()
                .equals(wiederholtesPasswortField.getValue())) {
            wiederholtesPasswortField.setErrorMessage(
                    "Die neuen Passwörter stimmen nicht überein."
            );
            wiederholtesPasswortField.setInvalid(true);
            return;
        }

        String email = getCurrentEmail();

        if (email == null || email.isBlank()) {
            Notification.show("Für dein Benutzerkonto ist keine E-Mail hinterlegt.");
            return;
        }

        try {
            resetService.passwortSetzen(
                    email,
                    resetCodeField.getValue(),
                    neuesPasswortField.getValue()
            );

            Notification.show("Passwort wurde geändert.");
            resetCodeField.clear();
            neuesPasswortField.clear();
            wiederholtesPasswortField.clear();

            resetCodeField.setVisible(false);
            codePruefenButton.setVisible(false);
            neuesPasswortField.setVisible(false);
            wiederholtesPasswortField.setVisible(false);
            passwortSpeichernButton.setVisible(false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            Notification.show(e.getMessage());
        } catch (RuntimeException e) {
            Notification.show("Das Passwort konnte nicht geändert werden.");
        }
    }

    private void bestaetigeKontoLoeschen() {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Konto dauerhaft löschen?");

        dialog.add(new Paragraph(
                "Dein Konto und zugehörige Daten werden gelöscht. "
                        + "Diese Aktion kann nicht rückgängig gemacht werden."
        ));

        Button abbrechen = new Button(
                "Abbrechen",
                event -> dialog.close()
        );

        Button bestaetigen = new Button(
                "Konto endgültig löschen",
                event -> {
                    Optional<User> aktuellerNutzer = authenticatedUser.get();

                    if (aktuellerNutzer.isEmpty()) {
                        dialog.close();
                        Notification.show(
                                "Dein Benutzerkonto wurde nicht gefunden."
                        );
                        return;
                    }

                    try {
                        userService.delete(aktuellerNutzer.get().getId());
                        dialog.close();
                        authenticatedUser.logout();
                        getUI().ifPresent(ui -> ui.navigate("login"));
                    } catch (RuntimeException exception) {
                        Notification.show(
                                "Das Konto konnte nicht gelöscht werden."
                        );
                    }
                }
        );

        bestaetigen.addThemeVariants(ButtonVariant.LUMO_ERROR);
        dialog.getFooter().add(abbrechen, bestaetigen);
        dialog.open();
    }

    private H2 createSectionTitle(String text) {
        H2 title = new H2(text);
        title.addClassName("karten-titel");
        return title;
    }

    private Div createDivider(String labelText) {
        Span label = new Span(labelText);
        label.addClassName("trennzeile-label");

        Div line = new Div();
        line.addClassName("trennzeile-linie");

        HorizontalLayout row = new HorizontalLayout(label, line);
        row.addClassName("trennzeile");
        row.setWidthFull();
        row.setPadding(false);
        row.setSpacing(false);
        row.setAlignItems(FlexComponent.Alignment.CENTER);

        Div wrapper = new Div(row);
        wrapper.setWidthFull();
        wrapper.addClassName("trennzeile-wrapper");
        return wrapper;
    }

    private void styleReadonlyValue() {
        String currentEmail = getCurrentEmail();

        aktuelleEmailAnzeige.setText(
                currentEmail.isBlank()
                        ? "Keine E-Mail hinterlegt"
                        : currentEmail
        );
        aktuelleEmailAnzeige.addClassName("readonly-wert");
    }

    private void styleCard(VerticalLayout card) {
        card.addClassName("einstellungen-karte");
        card.setWidthFull();
        card.setPadding(true);
        card.setSpacing(true);
        card.setAlignItems(FlexComponent.Alignment.STRETCH);
    }

    private String getCurrentEmail() {
        return authenticatedUser.get()
                .map(User::getEmail)
                .orElse("");
    }
}
