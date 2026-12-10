package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.service.RegistrierungService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.EmailField;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.VaadinServletResponse;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;

@Route(value = "registrieren", layout = MainLayout.class)
@AnonymousAllowed
public class RegistrierenView extends VerticalLayout {

    private static final String BURGUNDER = "#812f3b";
    private static final String TEXT = "#352c29";
    private static final String SEKUNDAER = "#7d716b";
    private static final String RAHMEN = "#e6d5c8";
    private static final String KARTE = "#fdf9f3";
    private static final String FELD_HINTERGRUND = "#f4ece2";
    private static final String FELD_RAHMEN = "#cbb6a8";

    private final RegistrierungService registrierungService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;

    private final EmailField emailField = new EmailField();
    private final PasswordField passwordField = new PasswordField();
    private final PasswordField repeatPasswordField = new PasswordField();

    public RegistrierenView(
            RegistrierungService registrierungService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository
    ) {
        this.registrierungService = registrierungService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;

        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setPadding(true);
        setSpacing(false);

        getStyle()
                .set("box-sizing", "border-box")
                .set("background-color", "#F7F0E7");

        configureEmailField();
        configurePasswordField(
                passwordField,
                "Mindestens " + RegistrierungService.MIN_PASSWORT_LAENGE
                        + " Zeichen");
        configurePasswordField(repeatPasswordField, null);

        add(createCard());
    }

    /** Baut die Karte mit Kopf, Formular und Abschlusszeile. */
    private Div createCard() {
        Div card = new Div();
        card.getStyle()
                .set("box-sizing", "border-box")
                .set("width", "min(100%, 480px)")
                .set("padding", "34px 34px 26px")
                .set("background", KARTE)
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "14px")
                .set("box-shadow", "0 10px 30px rgba(53, 44, 41, 0.09)")
                .set("font-family", "Arial, sans-serif")
                .set("color", TEXT);

        card.add(
                createKopf(),
                createFormular(),
                createFusszeile()
        );
        return card;
    }

    private Div createKopf() {
        Div kopf = new Div();
        kopf.getStyle()
                .set("box-sizing", "border-box")
                .set("margin-bottom", "22px");

        H2 title = new H2("Konto erstellen");
        title.getStyle()
                .set("font-family", "Georgia, serif")
                .set("font-size", "24px")
                .set("font-weight", "600")
                .set("line-height", "1.25")
                .set("margin", "0 0 6px")
                .set("color", TEXT);

        Paragraph subtitle = new Paragraph(
                "Ein Konto, alle Geschichten."
        );
        subtitle.getStyle()
                .set("font-size", "13px")
                .set("line-height", "1.5")
                .set("color", SEKUNDAER)
                .set("margin", "0");

        kopf.add(title, subtitle);
        return kopf;
    }

    private Div createFormular() {
        Div formular = new Div();
        formular.getStyle().set("box-sizing", "border-box");

        Button registerButton = new Button("Registrieren", event -> register());
        registerButton.setWidthFull();
        registerButton.getStyle()
                .set("height", "46px")
                .set("margin-top", "6px")
                .set("background-color", BURGUNDER)
                .set("color", "white")
                .set("border", "none")
                .set("border-radius", "7px")
                .set("font-size", "14px")
                .set("font-weight", "600")
                .set("cursor", "pointer");

        formular.add(
                createField("E-Mail", emailField),
                createField("Passwort", passwordField),
                createField("Passwort wiederholen", repeatPasswordField),
                registerButton
        );
        return formular;
    }

    private Div createFusszeile() {
        Div fuss = new Div();
        fuss.getStyle()
                .set("box-sizing", "border-box")
                .set("margin-top", "22px")
                .set("padding-top", "18px")
                .set("border-top", "1px solid " + RAHMEN);

        Span loginText = new Span("Du hast schon ein Konto?");
        loginText.getStyle()
                .set("font-size", "12.5px")
                .set("color", SEKUNDAER);

        Anchor loginLink = new Anchor("login", "Anmelden");
        loginLink.getStyle()
                .set("color", BURGUNDER)
                .set("font-size", "12.5px")
                .set("font-weight", "600")
                .set("text-decoration", "none");

        HorizontalLayout loginRow = new HorizontalLayout(loginText, loginLink);
        loginRow.setWidthFull();
        loginRow.setPadding(false);
        loginRow.setSpacing(true);
        loginRow.setAlignItems(FlexComponent.Alignment.CENTER);
        loginRow.setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        fuss.add(loginRow);
        return fuss;
    }

    private void configureEmailField() {
        emailField.setWidthFull();
        emailField.getElement().setAttribute("autocomplete", "email");
        emailField.getElement().setAttribute("autocapitalize", "off");
        styleField(emailField);
    }

    /**
     * Ohne Platzhalter, wenn keiner noetig ist: der Hinweis zur
     * Mindestlaenge steht bei Bedarf im Helper-Text.
     */
    private void configurePasswordField(PasswordField field, String hinweis) {
        field.setWidthFull();
        field.setRevealButtonVisible(true);
        field.getElement().setAttribute("autocomplete", "new-password");
        if (hinweis != null) {
            field.setHelperText(hinweis);
        }
        styleField(field);
        // Fehlermarkierung zuruecksetzen, sobald wieder getippt wird
        field.addValueChangeListener(event -> field.setInvalid(false));
    }

    private void styleField(Component field) {
        field.getStyle()
                .set("box-sizing", "border-box")
                .set("width", "100%")
                .set("--vaadin-input-field-background", FELD_HINTERGRUND)
                .set("--vaadin-input-field-border-color", FELD_RAHMEN)
                .set("--vaadin-input-field-border-radius", "7px")
                .set("--vaadin-input-field-value-font-size", "14px")
                .set("--vaadin-input-field-label-font-size", "14px")
                .set("--vaadin-input-field-label-color", TEXT)
                .set("--vaadin-input-field-helper-font-size", "11.5px")
                .set("--vaadin-input-field-helper-color", SEKUNDAER);
    }

    /**
     * Ein Feld mit Beschriftung. Der VerticalLayout wird ausdruecklich
     * links ausgerichtet, sonst zentriert Vaadin den Inhalt.
     */
    private VerticalLayout createField(String labelText, Component field) {
        VerticalLayout block = new VerticalLayout();
        block.setPadding(false);
        block.setSpacing(false);
        block.setWidthFull();
        block.setAlignItems(FlexComponent.Alignment.STRETCH);
        block.setDefaultHorizontalComponentAlignment(
                FlexComponent.Alignment.STRETCH);
        block.getStyle()
                .set("box-sizing", "border-box")
                .set("margin-bottom", "17px");

        Span label = new Span(labelText);
        label.getStyle()
                .set("display", "block")
                .set("width", "100%")
                .set("margin-bottom", "6px")
                .set("font-size", "12.5px")
                .set("font-weight", "600")
                .set("color", TEXT);

        block.add(label, field);
        return block;
    }

    private void register() {
        if (emailField.isEmpty()
                || passwordField.isEmpty()
                || repeatPasswordField.isEmpty()) {
            Notification.show("Bitte fülle alle Felder aus.");
            return;
        }

        if (passwordField.getValue().length()
                < RegistrierungService.MIN_PASSWORT_LAENGE) {
            String hinweis = "Das Passwort muss mindestens "
                    + RegistrierungService.MIN_PASSWORT_LAENGE
                    + " Zeichen haben.";
            passwordField.setErrorMessage(hinweis);
            passwordField.setInvalid(true);
            Notification.show(hinweis);
            return;
        }

        if (!passwordField.getValue().equals(repeatPasswordField.getValue())) {
            Notification.show("Die Passwörter stimmen nicht überein.");
            return;
        }

        try {
            String email = emailField.getValue().trim().toLowerCase();
            String passwort = passwordField.getValue();

            registrierungService.registrieren(email, passwort);

            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            email,
                            passwort
                    )
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            HttpServletRequest request = VaadinServletRequest.getCurrent();
            HttpServletResponse response = VaadinServletResponse.getCurrent();
            securityContextRepository.saveContext(context, request, response);

            getUI().ifPresent(ui -> ui.getPage().setLocation("mein-konto"));

        } catch (IllegalArgumentException | IllegalStateException e) {
            Notification.show(e.getMessage());
        } catch (RuntimeException e) {
            Notification.show(
                    "Die Registrierung ist fehlgeschlagen. Bitte versuche es erneut."
            );
        }
    }
}
