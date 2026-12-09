package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.KontoeinstellungenService;
import com.softwareprojekt.gruppe8.konto.service.PasswortResetService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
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
public class KontoeinstellungenView extends VerticalLayout {

    private static final String TEXT = "#352c29";
    private static final String SEKUNDAER = "#82766f";
    private static final String BURGUNDER = "#812f3b";
    private static final String RAHMEN = "#eadbd0";
    private static final String KARTE = "#fffdf9";

    private final AuthenticatedUser authenticatedUser;
    private final KontoeinstellungenService einstellungenService;
    private final PasswortResetService resetService;

    private final EmailField neueEmailField =
            new EmailField("Neue E-Mail-Adresse");
    private final EmailField aktuelleEmailField =
            new EmailField("E-Mail-Adresse");

    private final TextField resetCodeField =
            new TextField("E-Mail-Code");
    private final PasswordField neuesPasswortField =
            new PasswordField("Neues Passwort");
    private final PasswordField wiederholtesPasswortField =
            new PasswordField("Neues Passwort wiederholen");

    private final Button codePruefenButton =
            new Button("Code bestätigen");
    private final Button passwortSpeichernButton =
            new Button("Passwort ändern");

    public KontoeinstellungenView(
            AuthenticatedUser authenticatedUser,
            KontoeinstellungenService einstellungenService,
            PasswortResetService resetService
    ) {
        this.authenticatedUser = authenticatedUser;
        this.einstellungenService = einstellungenService;
        this.resetService = resetService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);
        setDefaultHorizontalComponentAlignment(FlexComponent.Alignment.STRETCH);

        getStyle()
                .set("box-sizing", "border-box")
                .set("max-width", "1200px")
                .set("margin", "0 auto")
                .set("background", "#F7F0E7");

        configureFields();

        add(
                createHeader(),
                createLoginDetailsCard(),
                createPrivacyNote()
        );
    }

    private void configureFields() {
        aktuelleEmailField.setWidthFull();
        aktuelleEmailField.setReadOnly(true);
        aktuelleEmailField.setValue(getCurrentEmail());
        styleField(aktuelleEmailField);

        neueEmailField.setWidthFull();
        neueEmailField.setPlaceholder("Neue E-Mail-Adresse eingeben");
        neueEmailField.getElement().setAttribute("autocomplete", "email");
        styleField(neueEmailField);

        resetCodeField.setWidthFull();
        resetCodeField.setMaxLength(6);
        resetCodeField.setAllowedCharPattern("[0-9]");
        resetCodeField.setPlaceholder("6-stelligen Code eingeben");
        resetCodeField.setVisible(false);
        styleField(resetCodeField);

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
        styleField(neuesPasswortField);

        wiederholtesPasswortField.setWidthFull();
        wiederholtesPasswortField.setRevealButtonVisible(true);
        wiederholtesPasswortField.getElement()
                .setAttribute("autocomplete", "new-password");
        wiederholtesPasswortField.setVisible(false);
        styleField(wiederholtesPasswortField);

        codePruefenButton.setVisible(false);
        passwortSpeichernButton.setVisible(false);
    }

    private Component createHeader() {
        H1 title = new H1("Konto & Einstellungen");
        title.getStyle()
                .set("font-family", "Georgia, serif")
                .set("font-size", "28px")
                .set("color", TEXT)
                .set("margin", "0");

        Paragraph subtitle = new Paragraph(
                "Verwalte deine E-Mail-Adresse, dein Passwort und dein Readly-Konto."
        );
        subtitle.getStyle()
                .set("font-size", "14px")
                .set("color", SEKUNDAER)
                .set("margin", "6px 0 0");

        VerticalLayout header = new VerticalLayout(title, subtitle);
        header.setPadding(false);
        header.setSpacing(false);
        return header;
    }

    private Component createLoginDetailsCard() {
        H2 title = createSectionTitle("Anmeldedaten");

        Button emailButton = new Button("E-Mail ändern", event -> changeEmail());
        styleOutlineButton(emailButton);

        VerticalLayout emailFields = new VerticalLayout(
                aktuelleEmailField,
                neueEmailField
        );
        emailFields.setPadding(false);
        emailFields.setSpacing(true);
        emailFields.setWidthFull();

        HorizontalLayout emailRow = new HorizontalLayout(emailFields, emailButton);
        emailRow.setWidthFull();
        emailRow.setAlignItems(FlexComponent.Alignment.END);
        emailRow.setSpacing(true);
        emailRow.setFlexGrow(1, emailFields);
        emailRow.getStyle().set("flex-wrap", "wrap");

        Div separator = createSeparator();

        Paragraph passwordHint = new Paragraph(
                "Lass dir einen Code an deine hinterlegte E-Mail-Adresse schicken. "
                        + "Nach der Bestätigung kannst du ein neues Passwort festlegen."
        );
        passwordHint.getStyle()
                .set("font-size", "13px")
                .set("color", SEKUNDAER)
                .set("margin", "0 0 12px");

        Button codeSendenButton = new Button(
                "Code an meine E-Mail senden",
                event -> codeAnfordern()
        );
        styleOutlineButton(codeSendenButton);
        codeSendenButton.setWidthFull();

        stylePrimaryButton(codePruefenButton);
        codePruefenButton.setWidthFull();
        codePruefenButton.addClickListener(event -> codeBestaetigen());

        stylePrimaryButton(passwortSpeichernButton);
        passwortSpeichernButton.setWidthFull();
        passwortSpeichernButton.addClickListener(event -> changePassword());

        VerticalLayout passwordFields = new VerticalLayout(
                passwordHint,
                codeSendenButton,
                resetCodeField,
                codePruefenButton,
                neuesPasswortField,
                wiederholtesPasswortField,
                passwortSpeichernButton
        );
        passwordFields.setPadding(false);
        passwordFields.setSpacing(true);
        passwordFields.setWidthFull();

        VerticalLayout card =
                new VerticalLayout(title, emailRow, separator, passwordFields);
        styleCard(card);
        return card;
    }

    private Component createPrivacyNote() {
        Span lockIcon = new Span();
        lockIcon.add(VaadinIcon.LOCK.create());
        lockIcon.getStyle().set("color", SEKUNDAER);

        Span noteText =
                new Span("Deine Anmeldedaten sind nur für dich sichtbar.");
        noteText.getStyle()
                .set("font-size", "12px")
                .set("color", SEKUNDAER);

        HorizontalLayout note = new HorizontalLayout(lockIcon, noteText);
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

    private H2 createSectionTitle(String text) {
        H2 title = new H2(text);
        title.getStyle()
                .set("font-family", "Georgia, serif")
                .set("font-size", "19px")
                .set("color", TEXT)
                .set("margin", "0");
        return title;
    }

    private Div createSeparator() {
        Div separator = new Div();
        separator.getStyle()
                .set("height", "1px")
                .set("width", "100%")
                .set("background", RAHMEN)
                .set("margin", "10px 0");
        return separator;
    }

    private void styleField(Component field) {
        field.getStyle()
                .set("--vaadin-input-field-border-radius", "6px")
                .set("--vaadin-input-field-border-color", RAHMEN)
                .set("--vaadin-input-field-background", "#fffdf9")
                .set("--vaadin-input-field-label-color", TEXT);
    }

    private void styleCard(VerticalLayout card) {
        card.setWidthFull();
        card.setPadding(true);
        card.setSpacing(true);
        card.getStyle()
                .set("box-sizing", "border-box")
                .set("background", KARTE)
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "8px")
                .set("box-shadow", "0 4px 14px rgba(53, 44, 41, 0.05)");
    }

    private void styleOutlineButton(Button button) {
        button.getStyle()
                .set("min-width", "180px")
                .set("border", "1px solid " + BURGUNDER)
                .set("border-radius", "6px")
                .set("background", "transparent")
                .set("color", BURGUNDER);
    }

    private void stylePrimaryButton(Button button) {
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        button.getStyle()
                .set("background", BURGUNDER)
                .set("color", "white")
                .set("border-radius", "6px");
    }

    private String getCurrentEmail() {
        return authenticatedUser.get()
                .map(User::getEmail)
                .orElse("");
    }
}