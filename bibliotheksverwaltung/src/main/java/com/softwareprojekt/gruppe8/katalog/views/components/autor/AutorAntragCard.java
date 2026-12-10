package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.service.AutorVerifizierungService;
import com.softwareprojekt.gruppe8.katalog.views.AutorDetailsView;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

public class AutorAntragCard extends Div {

    private static final String BURGUNDER = "#7A2E3A";
    private static final String TEXT = "var(--readly-text)";
    private static final String SEKUNDAER = "var(--readly-text-sekundaer)";
    private static final String FLAECHE = "var(--readly-flaeche)";
    private static final String RAHMEN = "var(--readly-rahmen)";

    private final AutorVerifizierungService verifizierungService;

    public AutorAntragCard(AutorVerifizierungService verifizierungService) {
        this.verifizierungService = verifizierungService;
        addClassName("autor-antrag-card");

        getStyle()
                .set("background", FLAECHE)
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "8px")
                .set("padding", "var(--lumo-space-l)")
                .set("box-sizing", "border-box")
                .set("display", "flex")
                .set("flex-direction", "column")
                .set("gap", "var(--lumo-space-m)");

        render();
    }

    private void render() {
        removeAll();

        H2 title = new H2("Autoren-Verifizierung");
        title.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.15rem")
                .set("margin", "0")
                .set("color", TEXT);
        add(title);

        var userOpt = verifizierungService.getCurrentUser();
        if (userOpt.isEmpty()) {
            add(createInfoText("Bitte melde dich an, um dich als Autorin oder Autor verifizieren zu lassen."));
            return;
        }

        User user = userOpt.get();
        AutorVerifizierungStatus status = user.getAutorVerifizierungStatus();

        if (status == AutorVerifizierungStatus.VERIFIED) {
            Span pill = new Span("✓ Verifizierte/r Autor/in");
            pill.addClassNames("autor-status-pill", "autor-status-verified");

            add(pill, createInfoText("Dein Konto ist als Autor/in freigeschaltet. Du kannst deine Autorenseite jetzt verwalten."));

            if (user.getAutor() != null) {
                Button zumProfilBtn = createPrimaryButton("Zu meiner Autorenseite");
                zumProfilBtn.addClickListener(e ->
                        UI.getCurrent().navigate(AutorDetailsView.class, user.getAutor().getId()));
                add(createActionFooter(zumProfilBtn));
            }
            return;
        }

        if (status == AutorVerifizierungStatus.PENDING) {
            Span pill = new Span("⏳ Antrag in Prüfung");
            pill.addClassNames("autor-status-pill", "autor-status-pending");

            add(pill, createInfoText("Dein Antrag für den Autorennamen „" + user.getAutorAntragName()
                    + "“ wird aktuell von einem Administrator geprüft."));
            return;
        }

        if (status == AutorVerifizierungStatus.REJECTED) {
            Span pill = new Span("✕ Antrag abgelehnt");
            pill.addClassNames("autor-status-pill", "autor-status-rejected");
            add(pill, createInfoText("Dein letzter Antrag wurde abgelehnt. Du kannst unten einen neuen Antrag einreichen."));
        }

        Paragraph info = createInfoText(
                "Lass dein Konto verifizieren, um deine eigene Autorenseite zu pflegen und unter deinem Autorennamen zu veröffentlichen."
        );

        TextField nameField = new TextField("Autorenname");
        nameField.setWidthFull();
        styleInputField(nameField);
        if (user.getAutorAntragName() != null) {
            nameField.setValue(user.getAutorAntragName());
        }

        TextArea begruendungField = new TextArea("Begründung / Nachweis");
        begruendungField.setWidthFull();
        begruendungField.setMinHeight("90px");
        styleInputField(begruendungField);

        Button antragBtn = createPrimaryButton("Als Autor verifizieren lassen");
        antragBtn.addClickListener(e -> {
            try {
                verifizierungService.antragStellen(nameField.getValue(), begruendungField.getValue());
                Notification.show("Verifizierungsantrag wurde eingereicht.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                render();
            } catch (Exception ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        add(info, nameField, begruendungField, createActionFooter(antragBtn));
    }

    private Paragraph createInfoText(String textContent) {
        Paragraph p = new Paragraph(textContent);
        p.getStyle()
                .set("margin", "0")
                .set("color", SEKUNDAER)
                .set("font-size", "0.9rem")
                .set("line-height", "1.45");
        return p;
    }

    private void styleInputField(Component feld) {
        feld.getStyle()
                .set("--lumo-border-radius-m", "6px")
                .set("--lumo-contrast-10pct", RAHMEN)
                .set("--lumo-primary-color", BURGUNDER);
    }

    private Button createPrimaryButton(String label) {
        Button btn = new Button(label);
        btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btn.getStyle()
                .set("background", BURGUNDER)
                .set("color", "white")
                .set("cursor", "pointer");
        return btn;
    }

    private HorizontalLayout createActionFooter(Button button) {
        HorizontalLayout aktionen = new HorizontalLayout(button);
        aktionen.setWidthFull();
        aktionen.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        aktionen.getStyle()
                .set("border-top", "1px solid " + RAHMEN)
                .set("padding-top", "16px")
                .set("margin-top", "4px");
        return aktionen;
    }
}