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

/**
 * Filter-Seitenleiste für die Katalogansicht.
 * Ermöglicht das Filtern von Büchern nach Genre, Sprache, Mindestbewertung
 * sowie dem Vorhandensein einer Leseprobe und bietet eine Zurücksetzen-Aktion.
 * 
 * @author Marco Mijatovic
 */
public class KatalogFilterSidebar extends VerticalLayout {

    private final CheckboxGroup<String> genreFilter = new CheckboxGroup<>();
    private final ComboBox<String> spracheFilter = new ComboBox<>("Sprache");
    private final ComboBox<String> bewertungFilter = new ComboBox<>("Bewertung");
    private final Checkbox leseprobeFilter = new Checkbox("Nur mit Leseprobe");

    /**
     * Erstellt die Filter-Seitenleiste und verknüpft alle Eingabeelemente mit den übergebenen Callbacks.
     *
     * @param verfuegbareGenres Liste der im Katalog verfügbaren Genres für die Checkbox-Gruppe
     * @param onFilterChanged   Callback, der bei jeder Änderung eines Filterwerts ausgelöst wird
     * @param onReset           Callback, der nach dem Zurücksetzen aller Filter ausgeführt wird
     */
    public KatalogFilterSidebar(List<String> verfuegbareGenres, Runnable onFilterChanged, Runnable onReset) {
        addClassName("katalog-sidebar");
        setPadding(true);
        setSpacing(true);

        // Header mit Titel und Toggle-Icon
        HorizontalLayout header = new HorizontalLayout();
        header.setWidthFull();
        header.setJustifyContentMode(JustifyContentMode.BETWEEN);
        header.setAlignItems(Alignment.CENTER);
        header.addClassName("katalog-sidebar__header");

        H3 title = new H3("Filter");
        title.addClassName("katalog-sidebar__title");

        Icon icon = VaadinIcon.SLIDERS.create();
        icon.setSize("18px");
        icon.addClassName("katalog-sidebar__icon");

        Icon chevron = VaadinIcon.CHEVRON_DOWN.create();
        chevron.setSize("18px");
        chevron.addClassName("katalog-sidebar__chevron");

        header.add(title, icon, chevron);




        // Genre-Mehrfachauswahl
        genreFilter.setLabel("Genre");
        genreFilter.setItems(verfuegbareGenres);
        genreFilter.addThemeVariants(CheckboxGroupVariant.LUMO_VERTICAL);
        genreFilter.addValueChangeListener(e -> onFilterChanged.run());

        // Sprachfilter
        spracheFilter.setItems("Alle Sprachen", "Deutsch", "Englisch", "Französisch", "Spanisch");
        spracheFilter.setValue("Alle Sprachen");
        spracheFilter.setWidthFull();
        spracheFilter.addValueChangeListener(e -> onFilterChanged.run());

        // Bewertungsfilter
        bewertungFilter.setItems("Alle Bewertungen", "Ab 4,5 Sterne", "Ab 4,0 Sterne");
        bewertungFilter.setValue("Alle Bewertungen");
        bewertungFilter.setWidthFull();
        bewertungFilter.addValueChangeListener(e -> onFilterChanged.run());

        // Leseproben-Filter
        leseprobeFilter.addValueChangeListener(e -> onFilterChanged.run());

        // Zurücksetzen-Button
        Button resetBtn = new Button("Zurücksetzen", e -> {
            resetValues();
            onReset.run();
        });
        resetBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resetBtn.addClassName("katalog-sidebar__reset-btn");

        Hr divider = new Hr();
        divider.addClassName("katalog-sidebar__divider");

        // Inhalt, der auf Mobilgeräten eingeklappt wird
        VerticalLayout filterBody = new VerticalLayout(
                genreFilter, divider, spracheFilter, bewertungFilter, leseprobeFilter, resetBtn
        );
        filterBody.setPadding(false);
        filterBody.setSpacing(true);
        filterBody.setWidthFull();
        filterBody.addClassName("katalog-sidebar__body");

        // Klick auf den Header schaltet "is-open" um
        header.addClickListener(e -> {
            boolean open = hasClassName("is-open");
            if (open) {
                removeClassName("is-open");
                chevron.getStyle().remove("transform");
            } else {
                addClassName("is-open");
                chevron.getStyle().set("transform", "rotate(180deg)");
            }
        });

        add(header, filterBody);
    }

    public void resetValues() {
        genreFilter.clear();
        spracheFilter.setValue("Alle Sprachen");
        bewertungFilter.setValue("Alle Bewertungen");
        leseprobeFilter.setValue(false);
    }

    /** @return die Menge der aktuell ausgewählten Genres */
    public Set<String> getSelectedGenres() { return genreFilter.getValue(); }

    /** @return die ausgewählte Sprache oder {@code "Alle Sprachen"} */
    public String getSelectedSprache() { return spracheFilter.getValue(); }

    /** @return der ausgewählte Bewertungsfilter oder {@code "Alle Bewertungen"} */
    public String getSelectedBewertung() { return bewertungFilter.getValue(); }

    /** @return {@code true}, wenn nur Bücher mit Leseprobe angezeigt werden sollen */
    public boolean isNurMitLeseprobe() { return leseprobeFilter.getValue(); }
}