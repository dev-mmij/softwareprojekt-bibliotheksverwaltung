package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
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
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private static final String BURGUNDER = "#812f3b";
    private static final String TEXT = "#352c29";
    private static final String SEKUNDAER = "#82766f";
    private static final String RAHMEN = "#eadbd0";

    private final AuthenticatedUser authenticatedUser;
    private final LoginForm loginForm = new LoginForm();

    public LoginView(AuthenticatedUser authenticatedUser) {
        this.authenticatedUser = authenticatedUser;

        setSizeFull();
        setPadding(true);
        setSpacing(false);

        getStyle()
                .set("box-sizing", "border-box")
                .set("background-color", "#F7F0E7")
                .set("font-family", "Arial, sans-serif")
                .set("color", TEXT);

        H2 pageTitle = new H2("Anmelden");
        pageTitle.getStyle()
                .set("align-self", "flex-start")
                .set("font-family", "Georgia, serif")
                .set("font-size", "22px")
                .set("margin", "0 0 4px")
                .set("color", TEXT);

        Paragraph pageSubtitle = new Paragraph(
                "Deine Bücher. Deine Geschichten. Dein Readly."
        );
        pageSubtitle.getStyle()
                .set("align-self", "flex-start")
                .set("font-size", "12px")
                .set("color", SEKUNDAER)
                .set("margin", "0");

        Div card = new Div();
        card.getStyle()
                .set("box-sizing", "border-box")
                .set("width", "min(100%, 520px)")
                .set("margin", "auto")
                .set("padding", "28px 32px")
                .set("background", "#fffdf9")
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "9px")
                .set("box-shadow", "0 8px 22px rgba(53, 44, 41, 0.08)")
                .set("color", TEXT);

        H2 welcomeTitle = new H2("Willkommen zurück");
        welcomeTitle.getStyle()
                .set("font-family", "Georgia, serif")
                .set("font-size", "20px")
                .set("margin", "0 0 5px")
                .set("color", TEXT);

        Paragraph description = new Paragraph(
                "Melde dich an und lies dort weiter, wo du aufgehört hast."
        );
        description.getStyle()
                .set("font-size", "14px")
                .set("color", SEKUNDAER)
                .set("margin", "0 0 18px");

        loginForm.setI18n(standardI18n());
        loginForm.setI18n(standardI18n());
        loginForm.setAction("login");
        loginForm.setForgotPasswordButtonVisible(false);
        loginForm.getElement().getStyle().set("width", "100%");

        Anchor forgotPassword = new Anchor(
                "passwort-vergessen",
                "Passwort vergessen?"
        );
        forgotPassword.getStyle()
                .set("display", "block")
                .set("text-align", "center")
                .set("margin", "10px 0 0")
                .set("color", BURGUNDER)
                .set("font-size", "12px")
                .set("text-decoration", "none");

        Hr separator = new Hr();
        separator.getStyle()
                .set("width", "100%")
                .set("border", "0")
                .set("border-top", "1px solid " + RAHMEN)
                .set("margin", "22px 0 16px");

        Span registerText = new Span("Noch kein Konto?");
        registerText.getStyle()
                .set("font-size", "12px")
                .set("color", SEKUNDAER);

        Anchor registerLink = new Anchor(
                "registrieren",
                "Jetzt registrieren"
        );
        registerLink.getStyle()
                .set("color", BURGUNDER)
                .set("font-size", "12px")
                .set("text-decoration", "none");

        HorizontalLayout registerRow =
                new HorizontalLayout(registerText, registerLink);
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
