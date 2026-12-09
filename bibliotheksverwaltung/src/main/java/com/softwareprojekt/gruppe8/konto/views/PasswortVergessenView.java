package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.service.PasswortResetService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@AnonymousAllowed
@PageTitle("Passwort vergessen | Readly")
@Route(value = "passwort-vergessen", layout = MainLayout.class)
public class PasswortVergessenView extends VerticalLayout {

    private static final String BURGUNDER = "#812f3b";
    private static final String TEXT = "#352c29";
    private static final String SEKUNDAER = "#82766f";
    private static final String RAHMEN = "#eadbd0";

    private final PasswortResetService resetService;
    private final Div card = new Div();

    private String email;
    private String code;

    public PasswortVergessenView(PasswortResetService resetService) {
        this.resetService = resetService;

        setSizeFull();
        setPadding(true);
        setSpacing(false);
        getStyle()
                .set("box-sizing", "border-box")
                .set("background-color", "#F7F0E7")
                .set("font-family", "Arial, sans-serif")
                .set("color", TEXT);

        card.getStyle()
                .set("box-sizing", "border-box")
                .set("width", "min(100%, 520px)")
                .set("margin", "auto")
                .set("padding", "28px 32px")
                .set("background", "#fffdf9")
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "9px")
                .set("box-shadow", "0 8px 22px rgba(53, 44, 41, 0.08)");

        add(card);
        zeigeEmailSchritt();
    }

    // ---------- Schritt 1: E-Mail ----------
    private void zeigeEmailSchritt() {
        EmailField emailField = new EmailField("E-Mail");
        emailField.setWidthFull();
        emailField.setRequiredIndicatorVisible(true);
        emailField.setErrorMessage("Bitte gib eine gültige E-Mail-Adresse ein.");

        Button senden = primaerButton("Code senden");
        senden.addClickShortcut(Key.ENTER);
        senden.addClickListener(e -> {
            if (emailField.isEmpty() || emailField.isInvalid()) {
                emailField.setInvalid(true);
                return;
            }
            try {
                email = emailField.getValue().trim();
                resetService.codeAnfordern(email);
                zeigeCodeSchritt();
            } catch (IllegalStateException ex) {
                fehler(ex.getMessage());
            }
        });

        setzeInhalt(
                "Passwort vergessen?",
                "Gib deine E-Mail-Adresse ein. Wir schicken dir einen Code zum Zurücksetzen.",
                emailField, senden, zurueckZumLogin()
        );
        emailField.focus();
    }

    // ---------- Schritt 2: Code ----------
    private void zeigeCodeSchritt() {
        TextField codeField = new TextField("Code");
        codeField.setWidthFull();
        codeField.setMaxLength(6);
        codeField.setAllowedCharPattern("[0-9]");
        codeField.setPlaceholder("123456");

        Button pruefen = primaerButton("Code prüfen");
        pruefen.addClickShortcut(Key.ENTER);
        pruefen.addClickListener(e -> {
            if (resetService.codePruefen(email, codeField.getValue())) {
                code = codeField.getValue().trim();
                zeigePasswortSchritt();
            } else {
                codeField.setErrorMessage("Der Code ist falsch oder abgelaufen.");
                codeField.setInvalid(true);
            }
        });

        Button erneut = new Button("Code erneut senden", e -> {
            try {
                resetService.codeAnfordern(email);
                Notification.show("Falls ein Konto existiert, wurde ein neuer Code gesendet.");
            } catch (IllegalStateException ex) {
                fehler(ex.getMessage());
            }
        });
        erneut.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        erneut.setWidthFull();
        erneut.getStyle().set("color", BURGUNDER);

        setzeInhalt(
                "Code eingeben",
                "Falls ein Konto mit " + email + " existiert, haben wir dir einen "
                        + "6-stelligen Code geschickt. Er ist 15 Minuten gültig.",
                codeField, pruefen, erneut, zurueckZumLogin()
        );
        codeField.focus();
    }

    // ---------- Schritt 3: Neues Passwort ----------
    private void zeigePasswortSchritt() {
        PasswordField passwort = new PasswordField("Neues Passwort");
        passwort.setWidthFull();
        passwort.setHelperText("Mindestens " + PasswortResetService.MIN_PASSWORT_LAENGE + " Zeichen");

        PasswordField wiederholung = new PasswordField("Passwort wiederholen");
        wiederholung.setWidthFull();

        Button speichern = primaerButton("Passwort speichern");
        speichern.addClickShortcut(Key.ENTER);
        speichern.addClickListener(e -> {
            passwort.setInvalid(false);
            wiederholung.setInvalid(false);

            if (passwort.getValue().length() < PasswortResetService.MIN_PASSWORT_LAENGE) {
                passwort.setErrorMessage("Das Passwort ist zu kurz.");
                passwort.setInvalid(true);
                return;
            }
            if (!passwort.getValue().equals(wiederholung.getValue())) {
                wiederholung.setErrorMessage("Die Passwörter stimmen nicht überein.");
                wiederholung.setInvalid(true);
                return;
            }
            try {
                resetService.passwortSetzen(email, code, passwort.getValue());
                Notification n = Notification.show(
                        "Dein Passwort wurde geändert. Du kannst dich jetzt anmelden.",
                        5000, Notification.Position.TOP_CENTER);
                n.addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                getUI().ifPresent(ui -> ui.navigate(LoginView.class));
            } catch (IllegalArgumentException ex) {
                passwort.setErrorMessage(ex.getMessage());
                passwort.setInvalid(true);
            } catch (IllegalStateException ex) {
                fehler(ex.getMessage());
                zeigeEmailSchritt();
            }
        });

        setzeInhalt(
                "Neues Passwort festlegen",
                "Wähle ein neues Passwort für dein Konto.",
                passwort, wiederholung, speichern
        );
        passwort.focus();
    }

    // ---------- Hilfsmethoden ----------
    private void setzeInhalt(String titel, String text, Component... inhalt) {
        card.removeAll();

        H2 h = new H2(titel);
        h.getStyle()
                .set("font-family", "Georgia, serif")
                .set("font-size", "20px")
                .set("margin", "0 0 5px")
                .set("color", TEXT);

        Paragraph p = new Paragraph(text);
        p.getStyle()
                .set("font-size", "14px")
                .set("color", SEKUNDAER)
                .set("margin", "0 0 18px");

        card.add(h, p);
        card.add(inhalt);
    }

    private Button primaerButton(String text) {
        Button b = new Button(text);
        b.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        b.setWidthFull();
        b.getStyle()
                .set("background-color", BURGUNDER)
                .set("margin-top", "16px");
        return b;
    }

    private Anchor zurueckZumLogin() {
        Anchor a = new Anchor("login", "Zurück zur Anmeldung");
        a.getStyle()
                .set("display", "block")
                .set("text-align", "center")
                .set("margin", "14px 0 0")
                .set("color", BURGUNDER)
                .set("font-size", "12px")
                .set("text-decoration", "none");
        return a;
    }

    private void fehler(String text) {
        Notification n = Notification.show(text, 5000, Notification.Position.TOP_CENTER);
        n.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
