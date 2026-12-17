package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;

/**
 * Dialog-Komponente zum Bearbeiten einer Autorenseite (Name, Biografie und Website).
 * Beim Klick auf „Speichern“ werden die eingegebenen Werte über einen Callback an die
 * aufrufende View zurückgegeben.
 * 
 * @author Marco Mijatovic
 */

@StyleSheet("./styles/katalog/components/autor/autor-bearbeiten-dialog.css")
public class AutorBearbeitenDialog extends Dialog {

    // Funktionales Interface zur Übergabe der geänderten Autorendaten beim Speichern.
    @FunctionalInterface
    public interface SaveCallback {
        // Wird ausgelöst, wenn der Nutzer auf „Speichern“ klickt
        void onSave(String name, String biografie, String website);
    }

    /**
     * Erstellt den Bearbeitungsdialog und befüllt die Eingabefelder mit den aktuellen Werten des Autors.
     *
     * @param autor        die zu bearbeitende Autor-Entität
     * @param saveCallback Callback, der beim Bestätigen der Änderungen ausgeführt wird
     */
    public AutorBearbeitenDialog(Autor autor, SaveCallback saveCallback) {
        setWidth("540px");
        setMaxWidth("95vw");

        H3 title = new H3("Autorenseite bearbeiten");
        title.addClassName("autor-bearbeiten-dialog__title");

        // Eingabefeld für den Autorennamen (Pflichtfeld)
        TextField nameField = new TextField("Autorenname / Pseudonym");
        nameField.setWidthFull();
        nameField.setRequired(true);
        nameField.setValue(autor.getName() != null ? autor.getName() : "");
        styleField(nameField);

        // Textbereich für die Biografie (max. 2000 Zeichen)
        TextArea bioField = new TextArea("Über mich / Biografie");
        bioField.setWidthFull();
        bioField.addClassName("autor-bearbeiten-dialog__textarea");
        bioField.setMaxLength(2000);
        bioField.setPlaceholder("Erzähle deinen Leserinnen und Lesern etwas über dich und deine Bücher...");
        bioField.setValue(autor.getBiografie() != null ? autor.getBiografie() : "");
        styleField(bioField);

        // Optionales Eingabefeld für Website oder Social-Media-Profil
        TextField websiteField = new TextField("Website / Social-Link (optional)");
        websiteField.setWidthFull();
        websiteField.setPlaceholder("https://...");
        websiteField.setValue(autor.getWebsite() != null ? autor.getWebsite() : "");
        styleField(websiteField);

        // Aktionsbuttons im Footer
        Button abbrechenBtn = new Button("Abbrechen", e -> close());
        abbrechenBtn.addClassName("autor-bearbeiten-dialog__btn-cancel");

        Button speichernBtn = new Button("Speichern", e -> {
            saveCallback.onSave(nameField.getValue(), bioField.getValue(), websiteField.getValue());
            close();
        });
        speichernBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichernBtn.addClassName("autor-bearbeiten-dialog__btn-save");

        HorizontalLayout footer = new HorizontalLayout(abbrechenBtn, speichernBtn);
        footer.setWidthFull();
        footer.setJustifyContentMode(FlexComponent.JustifyContentMode.END);
        footer.addClassName("autor-bearbeiten-dialog__footer");

        // Gesamtes Dialog-Layout zusammenbauen
        VerticalLayout content = new VerticalLayout(title, nameField, bioField, websiteField, footer);
        content.setPadding(false);
        content.setSpacing(true);

        add(content);
    }

    // Weist einem Eingabefeld die einheitliche CSS-Klasse für das Dialog-Design zu
    private void styleField(Component field) {
        field.addClassName("autor-bearbeiten-dialog__field");
    }
}
