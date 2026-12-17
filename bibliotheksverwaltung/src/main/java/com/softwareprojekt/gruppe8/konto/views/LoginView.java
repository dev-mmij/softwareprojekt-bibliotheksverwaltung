package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.login.LoginForm;
import com.vaadin.flow.component.login.LoginI18n;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinServletRequest;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.web.WebAttributes;

@AnonymousAllowed
@PageTitle("Anmelden | Readly")
@Route(value = "login", layout = MainLayout.class)
@StyleSheet("context://styles/konto/login.css")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final AuthenticatedUser authenticatedUser;
    private final LoginForm loginForm = new LoginForm();

    public LoginView(AuthenticatedUser authenticatedUser) {
        this.authenticatedUser = authenticatedUser;

        addClassName("login-view");
        setSizeFull();
        setPadding(true);
        setSpacing(false);

        H2 pageTitle = new H2("Anmelden");
        pageTitle.addClassName("seitentitel");

        Paragraph pageSubtitle = new Paragraph(
                "Deine Bücher. Deine Geschichten. Dein Readly."
        );
        pageSubtitle.addClassName("seitenuntertitel");

        Div card = new Div();
        card.addClassName("formular-karte");

        H2 welcomeTitle = new H2("Willkommen zurück");
        welcomeTitle.addClassName("karten-titel");

        Paragraph description = new Paragraph(
                "Melde dich an und lies dort weiter, wo du aufgehört hast."
        );
        description.addClassName("karten-text");

        loginForm.setI18n(standardI18n());
        loginForm.setAction("login");
        loginForm.setForgotPasswordButtonVisible(false);

        Anchor forgotPassword = new Anchor(
                "passwort-vergessen",
                "Passwort vergessen?"
        );
        forgotPassword.addClassName("text-link-block");

        Hr separator = new Hr();
        separator.addClassName("trennlinie");

        Span registerText = new Span("Noch kein Konto?");
        registerText.addClassName("zusatz-text");

        Anchor registerLink = new Anchor(
                "registrieren",
                "Jetzt registrieren"
        );
        registerLink.addClassName("text-link");

        HorizontalLayout registerRow =
                new HorizontalLayout(registerText, registerLink);
        registerRow.addClassName("zusatz-zeile");
        registerRow.setWidthFull();
        registerRow.setPadding(false);
        registerRow.setSpacing(true);
        registerRow.setJustifyContentMode(JustifyContentMode.CENTER);
        registerRow.setAlignItems(Alignment.CENTER);

        card.add(
                welcomeTitle,
                description,
                loginForm,
                forgotPassword,
                separator,
                registerRow
        );

        add(pageTitle, pageSubtitle, card);
    }

    private LoginI18n standardI18n() {
        LoginI18n i18n = new LoginI18n();

        LoginI18n.Form form = new LoginI18n.Form();
        form.setTitle("");
        form.setUsername("E-Mail");
        form.setPassword("Passwort");
        form.setSubmit("Anmelden");
        form.setForgotPassword("");

        LoginI18n.ErrorMessage errorMessage = new LoginI18n.ErrorMessage();
        errorMessage.setTitle("Anmeldung fehlgeschlagen");
        errorMessage.setMessage(
                "E-Mail Adresse oder Passwort ist nicht korrekt."
        );

        i18n.setForm(form);
        i18n.setErrorMessage(errorMessage);
        return i18n;
    }

    private LoginI18n gesperrtI18n() {
        LoginI18n i18n = new LoginI18n();

        LoginI18n.Form form = new LoginI18n.Form();
        form.setTitle("");
        form.setUsername("E-Mail");
        form.setPassword("Passwort");
        form.setSubmit("Anmelden");
        form.setForgotPassword("");

        LoginI18n.ErrorMessage errorMessage = new LoginI18n.ErrorMessage();
        errorMessage.setTitle("Konto gesperrt");
        errorMessage.setMessage(
                "Dieses Konto wurde von der Bibliotheksverwaltung gesperrt. "
                        + "Bitte wende dich an das Team, um die Sperre "
                        + "aufheben zu lassen."
        );

        i18n.setForm(form);
        i18n.setErrorMessage(errorMessage);
        return i18n;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (authenticatedUser.get().isPresent()) {
            event.forwardTo("");
            return;
        }

        boolean fehlerVorhanden = event.getLocation()
                .getQueryParameters()
                .getParameters()
                .containsKey("error");

        if (!fehlerVorhanden) {
            loginForm.setError(false);
            return;
        }

        if (istGesperrt()) {
            loginForm.setI18n(gesperrtI18n());
        } else {
            loginForm.setI18n(standardI18n());
        }

        loginForm.setError(true);
    }

    private boolean istGesperrt() {
        VaadinServletRequest request = (VaadinServletRequest)
                VaadinService.getCurrentRequest();

        if (request == null) {
            return false;
        }

        HttpSession session = request.getHttpServletRequest()
                .getSession(false);

        if (session == null) {
            return false;
        }

        Object fehler = session.getAttribute(
                WebAttributes.AUTHENTICATION_EXCEPTION
        );

        return fehler instanceof LockedException;
    }
}

