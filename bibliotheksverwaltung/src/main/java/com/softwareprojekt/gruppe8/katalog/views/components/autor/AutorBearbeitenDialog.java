package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

public class AutorBearbeitenDialog extends Dialog {

    @FunctionalInterface
    public interface SaveCallback {
        void onSave(String name, String biografie, String website);
    }

    private static final String BURGUNDER = "#7A2E3A";
    private static final String RAHMEN = "var(--readly-rahmen, #E5DCD0)";

    public AutorBearbeitenDialog(Autor autor, SaveCallback saveCallback) {
        setWidth("540px");
        setMaxWidth("95vw");

        H3 title = new H3("Autorenseite bearbeiten");
        title.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift, Georgia, serif)")
                .set("margin", "0")
                .set("color", "var(--readly-text, #2b211e)");

        TextField nameField = new TextField("Autorenname / Pseudonym");
        nameField.setWidthFull();
        nameField.setRequired(true);
        nameField.setValue(autor.getName() != null ? autor.getName() : "");
        styleField(nameField);

        TextArea bioField = new TextArea("Über mich / Biografie");
        bioField.setWidthFull();
        bioField.setMinHeight("140px");
        bioField.setMaxLength(2000);
        bioField.setPlaceholder("Erzähle deinen Leserinnen und Lesern etwas über dich und deine Bücher...");
        bioField.setValue(autor.getBiografie() != null ? autor.getBiografie() : "");
        styleField(bioField);

        TextField websiteField = new TextField("Website / Social-Link (optional)");
        websiteField.setWidthFull();
        websiteField.setPlaceholder("https://...");
        websiteField.setValue(autor.getWebsite() != null ? autor.getWebsite() : "");
        styleField(websiteField);

        Button abbrechenBtn = new Button("Abbrechen", e -> close());
        abbrechenBtn.getStyle()
                .set("background", "transparent")
                .set("color", BURGUNDER)
                .set("border", "1px solid " + BURGUNDER)
                .set("cursor", "pointer");

        Button speichernBtn = new Button("Speichern", e -> {
            saveCallback.onSave(nameField.getValue(), bioField.getValue(), websiteField.getValue());
            close();
        });
        speichernBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichernBtn.getStyle()
                .set("background", BURGUNDER)
                .set("color", "white")
                .set("cursor", "pointer");

        HorizontalLayout footer = new HorizontalLayout(abbrechenBtn, speichernBtn);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.getStyle()
                .set("border-top", "1px solid " + RAHMEN)
                .set("padding-top", "14px")
                .set("margin-top", "6px");

        VerticalLayout content = new VerticalLayout(title, nameField, bioField, websiteField, footer);
        content.setPadding(false);
        content.setSpacing(true);

        add(content);
    }

    private void styleField(Component field) {
        field.getStyle()
                .set("--lumo-border-radius-m", "6px")
                .set("--lumo-contrast-10pct", RAHMEN)
                .set("--lumo-primary-color", BURGUNDER);
    }
}