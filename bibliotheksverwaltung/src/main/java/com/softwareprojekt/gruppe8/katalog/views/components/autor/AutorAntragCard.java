package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.service.AutorVerifizierungService;
import com.softwareprojekt.gruppe8.katalog.views.AutorDetailsView;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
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

/**
 * UI-Komponente (Card) zur Beantragung und Anzeige des Autoren-Verifizierungsstatus.
 * Stellt je nach aktuellem Status des eingeloggten Nutzers entweder eine Statusmeldung
 * oder das Antragsformular dar.
 * 
 * @author Marco Mijatovic
 */

@StyleSheet("./styles/katalog/components/autor/autor-antrag-card.css")
public class AutorAntragCard extends Div {

    private final AutorVerifizierungService verifizierungService;

    //Erstellt die Card und rendert den initialen Zustand anhand des aktuellen Nutzers
    public AutorAntragCard(AutorVerifizierungService verifizierungService) {
        this.verifizierungService = verifizierungService;
        addClassName("autor-antrag-card");

        render();
    }

    // Baut den Inhalt der Card abhängig vom Login- und Verifizierungsstatus neu auf
    private void render() {
        removeAll();

        H2 title = new H2("Autoren-Verifizierung");
        title.addClassName("autor-antrag-card__title");
        add(title);

        // Nicht eingeloggte Nutzer erhalten nur einen Hinweis auf den benötigten Login
        var userOpt = verifizierungService.getCurrentUser();
        if (userOpt.isEmpty()) {
            add(createInfoText("Bitte melde dich an, um dich als Autorin oder Autor verifizieren zu lassen."));
            return;
        }

        User user = userOpt.get();
        AutorVerifizierungStatus status = user.getAutorVerifizierungStatus();

        // Bereits verifizierte/r Autor/in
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

        // Antrag wird aktuell geprüft
        if (status == AutorVerifizierungStatus.PENDING) {
            Span pill = new Span("⏳ Antrag in Prüfung");
            pill.addClassNames("autor-status-pill", "autor-status-pending");

            add(pill, createInfoText("Dein Antrag für den Autorennamen „" + user.getAutorAntragName()
                    + "“ wird aktuell von einem Administrator geprüft."));
            return;
        }

        // Vorheriger Antrag wurde abgelehnt – erneute Einreichung darunter weiterhin möglich
        if (status == AutorVerifizierungStatus.REJECTED) {
            Span pill = new Span("✕ Antrag abgelehnt");
            pill.addClassNames("autor-status-pill", "autor-status-rejected");
            add(pill, createInfoText("Dein letzter Antrag wurde abgelehnt. Du kannst unten einen neuen Antrag einreichen."));
        }

        // Antragsformular anzeigen (bei NONE oder REJECTED)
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
        begruendungField.addClassName("autor-antrag-card__textarea");
        styleInputField(begruendungField);

        Button antragBtn = createPrimaryButton("Als Autor verifizieren lassen");
        antragBtn.addClickListener(e -> {
            try {
                verifizierungService.antragStellen(nameField.getValue(), begruendungField.getValue());
                Notification.show("Verifizierungsantrag wurde eingereicht.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                // UI aktualisieren, damit direkt der Status "PENDING" angezeigt wird
                render();
            } catch (Exception ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });

        add(info, nameField, begruendungField, createActionFooter(antragBtn));
    }

    /**
     * Erzeugt einen einheitlich gestylten Informationstext.
     *
     * @param textContent der anzuzeigende Text
     * @return formatierter {@link Paragraph}
     */
    private Paragraph createInfoText(String textContent) {
        Paragraph p = new Paragraph(textContent);
        p.addClassName("autor-antrag-card__info");
        return p;
    }

    /**
     * Weist Eingabefeldern die gemeinsame CSS-Klasse für das Card-Design zu.
     *
     * @param feld Eingabekomponente (z. B. {@link TextField} oder {@link TextArea})
     */
    private void styleInputField(Component feld) {
        feld.addClassName("autor-antrag-card__input");
    }

    /**
     * Erstellt einen primären Aktionsbutton im Readly-Burgunder-Stil.
     *
     * @param label Beschriftung des Buttons
     * @return gestylter {@link Button}
     */
    private Button createPrimaryButton(String label) {
        Button btn = new Button(label);
        btn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        btn.addClassName("autor-antrag-card__primary-btn");
        return btn;
    }

    /**
     * Erstellt den rechtsbündigen Footer-Bereich mit oberer Trennlinie für den Hauptbutton.
     *
     * @param button der im Footer darzustellende Button
     * @return {@link HorizontalLayout} als Footer-Container
     */
    private HorizontalLayout createActionFooter(Button button) {
        HorizontalLayout aktionen = new HorizontalLayout(button);
        aktionen.setWidthFull();
        aktionen.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        aktionen.addClassName("autor-antrag-card__footer");
        return aktionen;
    }
}