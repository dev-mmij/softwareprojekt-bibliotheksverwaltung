package com.softwareprojekt.gruppe8.katalog.views.components.buchdetails;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;

import java.util.List;

public class BuchAngabenCard extends Div {

    private final TextField titelField = new TextField("Buchtitel");
    private final ComboBox<String> autorField = new ComboBox<>("Autor/in");
    private final ComboBox<String> genreField = new ComboBox<>("Genre");
    private final TextArea klappentextField = new TextArea("Klappentext");
    private final ComboBox<String> spracheField = new ComboBox<>("Sprache");
    private final IntegerField seitenField = new IntegerField("Seiten");
    private final TextField isbnField = new TextField("ISBN");

    public BuchAngabenCard(List<String> autoren, List<String> genres, Runnable onChange) {
        addClassName("readly-upload-card");

        H3 heading = new H3("Buchangaben");
        heading.addClassName("readly-upload-card-title");

        titelField.setRequiredIndicatorVisible(true);
        titelField.setWidthFull();
        titelField.setPlaceholder("Titel des Buches eingeben");
        titelField.setValueChangeMode(ValueChangeMode.LAZY);
        titelField.setValueChangeTimeout(600);

        autorField.setRequiredIndicatorVisible(true);
        autorField.setItems(autoren);
        autorField.setAllowCustomValue(true);
        autorField.addCustomValueSetListener(e -> autorField.setValue(e.getDetail()));
        autorField.setWidthFull();

        genreField.setRequiredIndicatorVisible(true);
        genreField.setItems(genres);
        genreField.setWidthFull();

        Div rowAuthorGenre = new Div(autorField, genreField);
        rowAuthorGenre.addClassName("form-row-two-cols");

        klappentextField.setRequiredIndicatorVisible(true);
        klappentextField.setWidthFull();
        klappentextField.setMinHeight("120px");
        klappentextField.setPlaceholder("Worum geht es in deinem Buch?");

        spracheField.setRequiredIndicatorVisible(true);
        spracheField.setItems("Deutsch", "Englisch", "Französisch", "Spanisch");
        spracheField.setValue("Deutsch");
        spracheField.setWidthFull();

        seitenField.setMin(1);
        seitenField.setMax(10000);
        seitenField.setPlaceholder("z. B. 284");
        seitenField.setWidthFull();

        isbnField.setPlaceholder("z. B. 978-3-442-49215-2");
        isbnField.setWidthFull();
        isbnField.setValueChangeMode(ValueChangeMode.LAZY);
        isbnField.setValueChangeTimeout(400);

        Div rowLangPagesIsbn = new Div(spracheField, seitenField, isbnField);
        rowLangPagesIsbn.addClassName("form-row-three-cols");

        titelField.addValueChangeListener(e -> onChange.run());
        autorField.addValueChangeListener(e -> onChange.run());
        genreField.addValueChangeListener(e -> onChange.run());
        klappentextField.addValueChangeListener(e -> onChange.run());
        spracheField.addValueChangeListener(e -> onChange.run());
        seitenField.addValueChangeListener(e -> onChange.run());
        isbnField.addValueChangeListener(e -> onChange.run());

        add(heading, titelField, rowAuthorGenre, klappentextField, rowLangPagesIsbn);
    }

    public String getTitel() { return titelField.getValue(); }
    public String getAutor() { return autorField.getValue(); }
    public String getGenre() { return genreField.getValue(); }
    public String getKlappentext() { return klappentextField.getValue(); }
    public String getSprache() { return spracheField.getValue(); }
    public Integer getSeiten() { return seitenField.getValue(); }
    public String getIsbn() { return isbnField.getValue(); }
}