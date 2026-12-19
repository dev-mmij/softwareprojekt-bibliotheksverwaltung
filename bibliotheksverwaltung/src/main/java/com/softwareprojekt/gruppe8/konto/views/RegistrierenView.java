package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.service.RegistrierungService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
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
@StyleSheet("context://styles/konto/registrieren.css")
public class RegistrierenView extends VerticalLayout {

    private static final String EMAIL_REGEX =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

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

        addClassName("registrieren-view");
        setSizeFull();
        setAlignItems(Alignment.CENTER);
        setJustifyContentMode(JustifyContentMode.CENTER);
        setPadding(true);
        setSpacing(false);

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
        card.addClassName("registrieren-karte");

        card.add(
                createKopf(),
                createFormular(),
                createFusszeile()
        );
        return card;
    }

    private Div createKopf() {
        Div kopf = new Div();
        kopf.addClassName("karten-kopf");

        H2 title = new H2("Konto erstellen");
        title.addClassName("karten-titel");

        Paragraph subtitle = new Paragraph("Ein Konto, alle Geschichten.");
        subtitle.addClassName("karten-text");

        kopf.add(title, subtitle);
        return kopf;
    }

    private Div createFormular() {
        Div formular = new Div();
        formular.addClassName("formular");

        Button registerButton = new Button("Registrieren", event -> register());
        registerButton.setWidthFull();
        registerButton.addClassName("registrieren-button");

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
        fuss.addClassName("fusszeile");

        Span loginText = new Span("Du hast schon ein Konto?");
        loginText.addClassName("fusszeile-text");

        Anchor loginLink = new Anchor("login", "Anmelden");
        loginLink.addClassName("fusszeile-link");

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
        emailField.setRequired(true);
        emailField.setRequiredIndicatorVisible(true);
        emailField.setErrorMessage("Bitte gib eine gültige E-Mail-Adresse ein.");
        emailField.setPattern(EMAIL_REGEX);
        emailField.getElement().setAttribute("autocomplete", "email");
        emailField.getElement().setAttribute("autocapitalize", "off");
        emailField.addValueChangeListener(event -> emailField.setInvalid(false));
    }

    private void configurePasswordField(PasswordField field, String hinweis) {
        field.setWidthFull();
        field.setRevealButtonVisible(true);
        field.getElement().setAttribute("autocomplete", "new-password");

        if (hinweis != null) {
            field.setHelperText(hinweis);
        }

        // Fehlermarkierung zurücksetzen, sobald wieder getippt wird.
        field.addValueChangeListener(event -> field.setInvalid(false));
    }

    private VerticalLayout createField(String labelText, Component field) {
        VerticalLayout block = new VerticalLayout();
        block.addClassName("feld-block");
        block.setPadding(false);
        block.setSpacing(false);
        block.setWidthFull();
        block.setAlignItems(FlexComponent.Alignment.STRETCH);
        block.setDefaultHorizontalComponentAlignment(
                FlexComponent.Alignment.STRETCH);

        Span label = new Span(labelText);
        label.addClassName("feld-label");

        block.add(label, field);
        return block;
    }

    private void register() {
        String email = emailField.getValue() == null
                ? ""
                : emailField.getValue().trim().toLowerCase();

        if (email.isBlank()) {
            emailField.setInvalid(true);
            emailField.setErrorMessage("Bitte gib eine E-Mail-Adresse ein.");
            Notification.show("Bitte gib eine E-Mail-Adresse ein.");
            return;
        }

        if (!email.matches(EMAIL_REGEX)) {
            emailField.setInvalid(true);
            emailField.setErrorMessage("Bitte gib eine gültige E-Mail-Adresse ein.");
            Notification.show("Bitte gib eine gültige E-Mail-Adresse ein.");
            return;
        }

        if (passwordField.isEmpty() || repeatPasswordField.isEmpty()) {
            Notification.show("Bitte fülle alle Felder aus.");
            return;
        }

        try {
            String passwort = passwordField.getValue();

            registrierungService.registrieren(
                    email,
                    passwort,
                    repeatPasswordField.getValue()
            );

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