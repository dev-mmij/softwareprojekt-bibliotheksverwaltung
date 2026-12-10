package com.softwareprojekt.gruppe8.katalog.views.components.katalog;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.CheckboxGroupVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.List;
import java.util.Set;

public class KatalogFilterSidebar extends VerticalLayout {

    private final CheckboxGroup<String> genreFilter = new CheckboxGroup<>();
    private final ComboBox<String> spracheFilter = new ComboBox<>("Sprache");
    private final ComboBox<String> bewertungFilter = new ComboBox<>("Bewertung");
    private final Checkbox leseprobeFilter = new Checkbox("Nur mit Leseprobe");

    public KatalogFilterSidebar(List<String> verfuegbareGenres, Runnable onFilterChanged, Runnable onReset) {
        addClassName("katalog-sidebar");
        setPadding(true);
        setSpacing(true);

        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setJustifyContentMode(JustifyContentMode.BETWEEN);
        header.setAlignItems(Alignment.CENTER);

        H3 title = new H3("Filter");
        title.getStyle().set("margin", "0").set("font-family", "var(--readly-schrift-ueberschrift)");
        Icon icon = VaadinIcon.SLIDERS.create();
        icon.setSize("18px");
        icon.getStyle().set("color", "var(--readly-primaer)");
        header.add(title, icon);

        genreFilter.setLabel("Genre");
        genreFilter.setItems(verfuegbareGenres);
        genreFilter.addThemeVariants(CheckboxGroupVariant.LUMO_VERTICAL);
        genreFilter.addValueChangeListener(e -> onFilterChanged.run());

        spracheFilter.setItems("Alle Sprachen", "Deutsch", "Englisch", "Französisch", "Spanisch");
        spracheFilter.setValue("Alle Sprachen");
        spracheFilter.setWidthFull();
        spracheFilter.addValueChangeListener(e -> onFilterChanged.run());

        bewertungFilter.setItems("Alle Bewertungen", "Ab 4,5 Sterne", "Ab 4,0 Sterne");
        bewertungFilter.setValue("Alle Bewertungen");
        bewertungFilter.setWidthFull();
        bewertungFilter.addValueChangeListener(e -> onFilterChanged.run());

        leseprobeFilter.addValueChangeListener(e -> onFilterChanged.run());

        Button resetBtn = new Button("Zurücksetzen", e -> {
            resetValues();
            onReset.run();
        });
        resetBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resetBtn.getStyle().set("padding-left", "0").set("cursor", "pointer");

        Hr divider = new Hr();
        divider.getStyle().set("margin", "0.25rem 0").set("border-color", "var(--readly-rahmen)");

        add(header, genreFilter, divider, spracheFilter, bewertungFilter, leseprobeFilter, resetBtn);
    }

    public void resetValues() {
        genreFilter.clear();
        spracheFilter.setValue("Alle Sprachen");
        bewertungFilter.setValue("Alle Bewertungen");
        leseprobeFilter.setValue(false);
    }

    public Set<String> getSelectedGenres() { return genreFilter.getValue(); }
    public String getSelectedSprache() { return spracheFilter.getValue(); }
    public String getSelectedBewertung() { return bewertungFilter.getValue(); }
    public boolean isNurMitLeseprobe() { return leseprobeFilter.getValue(); }
}