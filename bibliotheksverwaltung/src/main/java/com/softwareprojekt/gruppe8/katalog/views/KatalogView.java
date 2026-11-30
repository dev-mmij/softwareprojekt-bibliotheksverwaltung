package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.CheckboxGroupVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@PageTitle("Buchkatalog")
@Route(value = "katalog", layout = MainLayout.class)
@Menu(title = "Büchersuche", order = 4, icon = LineAwesomeIconUrl.SEARCH_SOLID)
@PermitAll
public class KatalogView extends VerticalLayout {

    // Farbpalette passend zum Readly-Design
    private static final String BG_CREAM = "#F7F3EB";
    private static final String CARD_BG = "#FFFDF9";
    private static final String BORDER_COLOR = "#E6DFD3";
    private static final String ACCENT_BURGUNDY = "#732238";
    private static final String TEXT_DARK = "#241E1C";
    private static final String TEXT_MUTED = "#6E655F";

    private final BuchService buchService;

    // Such- & Filter-Komponenten
    private final TextField searchField = new TextField();
    private final CheckboxGroup<String> genreFilter = new CheckboxGroup<>();
    private final ComboBox<String> spracheFilter = new ComboBox<>("Sprache");
    private final ComboBox<String> bewertungFilter = new ComboBox<>("Bewertung");
    private final Checkbox leseprobeFilter = new Checkbox("Nur mit Leseprobe");
    private final ComboBox<String> sortComboBox = new ComboBox<>();

    // Ergebnis-Bereich
    private final Span resultCountLabel = new Span();
    private final Span footerInfoLabel = new Span();
    private final VerticalLayout cardsContainer = new VerticalLayout();

    public KatalogView(BuchService buchService) {
        this.buchService = buchService;

        setSizeFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("background-color", BG_CREAM);
        getStyle().set("padding", "2rem 2.5rem");
        getStyle().set("overflow-y", "auto");

        add(
            createHeader(),
            createSearchBar(),
            createMainContent()
        );

        loadAvailableGenres();
        updateList();
    }

    private Component createHeader() {
        VerticalLayout header = new VerticalLayout();
        header.setPadding(false);
        header.setSpacing(false);
        header.getStyle().set("margin-bottom", "0.5rem");

        H1 title = new H1("Buch suchen");
        title.getStyle()
            .set("margin", "0")
            .set("font-family", "Georgia, 'Times New Roman', serif")
            .set("font-size", "2.1rem")
            .set("color", TEXT_DARK);

        Paragraph subtitle = new Paragraph("Finde Geschichten, die zu dir passen. Und solche, die dich überraschen.");
        subtitle.getStyle()
            .set("margin", "0.35rem 0 0 0")
            .set("color", TEXT_MUTED)
            .set("font-size", "0.95rem");

        header.add(title, subtitle);
        return header;
    }

    private Component createSearchBar() {
        HorizontalLayout searchRow = new HorizontalLayout();
        searchRow.setWidthFull();
        searchRow.setAlignItems(FlexComponent.Alignment.CENTER);
        searchRow.setSpacing(true);

        searchField.setPlaceholder("Titel, Autor oder ISBN suchen...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setWidthFull();
        searchField.getStyle()
            .set("--vaadin-input-field-background", CARD_BG)
            .set("--vaadin-input-field-border-width", "1px")
            .set("--vaadin-input-field-border-color", BORDER_COLOR)
            .set("--vaadin-input-field-border-radius", "10px");
        searchField.addValueChangeListener(e -> updateList());

        Button searchButton = new Button("Suchen", e -> updateList());
        searchButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        searchButton.getStyle()
            .set("background-color", ACCENT_BURGUNDY)
            .set("color", "white")
            .set("border-radius", "10px")
            .set("padding", "0 1.5rem")
            .set("height", "42px")
            .set("cursor", "pointer");

        searchRow.add(searchField, searchButton);
        searchRow.setFlexGrow(1, searchField);
        return searchRow;
    }

    private Component createMainContent() {
        HorizontalLayout layout = new HorizontalLayout();
        layout.setWidthFull();
        layout.setAlignItems(FlexComponent.Alignment.START);
        layout.getStyle().set("gap", "1.75rem");
        layout.getStyle().set("margin-top", "0.75rem");

        Component sidebar = createFilterSidebar();
        Component resultsArea = createResultsArea();

        layout.add(sidebar, resultsArea);
        layout.setFlexGrow(1, resultsArea);
        return layout;
    }

    private Component createFilterSidebar() {
        VerticalLayout sidebar = new VerticalLayout();
        sidebar.setWidth("260px");
        sidebar.setMinWidth("260px");
        sidebar.setPadding(true);
        sidebar.setSpacing(true);
        sidebar.getStyle()
            .set("background-color", CARD_BG)
            .set("border", "1px solid " + BORDER_COLOR)
            .set("border-radius", "14px")
            .set("box-shadow", "0 2px 8px rgba(36, 30, 28, 0.04)");

        // Kopfzeile "Filter" + Icon
        HorizontalLayout filterHeader = new HorizontalLayout();
        filterHeader.setWidthFull();
        filterHeader.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        filterHeader.setAlignItems(FlexComponent.Alignment.CENTER);

        H3 filterTitle = new H3("Filter");
        filterTitle.getStyle()
            .set("margin", "0")
            .set("font-family", "Georgia, serif")
            .set("font-size", "1.15rem")
            .set("color", TEXT_DARK);

        Icon slidersIcon = VaadinIcon.SLIDERS.create();
        slidersIcon.setSize("18px");
        slidersIcon.getStyle().set("color", ACCENT_BURGUNDY);

        filterHeader.add(filterTitle, slidersIcon);

        // Genre-Checkboxen
        genreFilter.setLabel("Genre");
        genreFilter.addThemeVariants(CheckboxGroupVariant.LUMO_VERTICAL);
        genreFilter.getStyle().set("--vaadin-checkbox-checked-background", ACCENT_BURGUNDY);
        genreFilter.addValueChangeListener(e -> updateList());

        // Sprache-Dropdown
        spracheFilter.setItems("Alle Sprachen", "Deutsch", "Englisch");
        spracheFilter.setValue("Alle Sprachen");
        spracheFilter.setWidthFull();
        spracheFilter.addValueChangeListener(e -> updateList());

        // Bewertung-Dropdown
        bewertungFilter.setItems("Alle Bewertungen", "Ab 4,5 Sterne", "Ab 4,0 Sterne");
        bewertungFilter.setValue("Alle Bewertungen");
        bewertungFilter.setWidthFull();
        bewertungFilter.addValueChangeListener(e -> updateList());

        // Leseprobe-Checkbox
        leseprobeFilter.addValueChangeListener(e -> updateList());

        // Zurücksetzen-Button
        Button resetButton = new Button("Zurücksetzen", e -> {
            searchField.clear();
            genreFilter.clear();
            spracheFilter.setValue("Alle Sprachen");
            bewertungFilter.setValue("Alle Bewertungen");
            leseprobeFilter.setValue(false);
            sortComboBox.setValue("Relevanz");
            updateList();
        });
        resetButton.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        resetButton.getStyle()
            .set("color", ACCENT_BURGUNDY)
            .set("padding-left", "0")
            .set("cursor", "pointer");

        sidebar.add(
            filterHeader,
            genreFilter,
            createDivider(),
            spracheFilter,
            bewertungFilter,
            leseprobeFilter,
            resetButton
        );
        return sidebar;
    }

    private Component createResultsArea() {
        VerticalLayout rightColumn = new VerticalLayout();
        rightColumn.setPadding(false);
        rightColumn.setSpacing(true);
        rightColumn.setWidthFull();

        // Obere Leiste: Trefferanzahl + Sortierung
        HorizontalLayout topBar = new HorizontalLayout();
        topBar.setWidthFull();
        topBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        topBar.setAlignItems(FlexComponent.Alignment.CENTER);

        resultCountLabel.getStyle()
            .set("font-weight", "600")
            .set("color", TEXT_DARK)
            .set("font-size", "0.95rem");

        sortComboBox.setItems("Relevanz", "Titel (A–Z)", "Seitenzahl (aufsteigend)", "Seitenzahl (absteigend)");
        sortComboBox.setValue("Relevanz");
        sortComboBox.setWidth("200px");
        sortComboBox.getStyle().set("--vaadin-input-field-background", CARD_BG);
        sortComboBox.addValueChangeListener(e -> updateList());

        topBar.add(resultCountLabel, sortComboBox);

        // Container für die Buch-Karten
        cardsContainer.setPadding(false);
        cardsContainer.setSpacing(true);
        cardsContainer.setWidthFull();

        // Fußzeile
        footerInfoLabel.getStyle()
            .set("color", TEXT_MUTED)
            .set("font-size", "0.85rem")
            .set("margin-top", "0.5rem");

        rightColumn.add(topBar, cardsContainer, footerInfoLabel);
        return rightColumn;
    }

    private Component createBookCard(Buch buch) {
        HorizontalLayout card = new HorizontalLayout();
        card.setWidthFull();
        card.setPadding(true);
        card.setAlignItems(FlexComponent.Alignment.STRETCH);
        card.getStyle()
            .set("background-color", CARD_BG)
            .set("border", "1px solid " + BORDER_COLOR)
            .set("border-radius", "14px")
            .set("padding", "1.1rem 1.35rem")
            .set("gap", "1.25rem")
            .set("box-shadow", "0 2px 6px rgba(36, 30, 28, 0.03)");

        // 1. Links: Buchcover
        Image cover = new Image(buch.getCoverUrl(), "Cover von " + buch.getTitel());
        cover.setWidth("88px");
        cover.setHeight("132px");
        cover.getStyle()
            .set("object-fit", "cover")
            .set("border-radius", "6px")
            .set("box-shadow", "0 3px 8px rgba(0, 0, 0, 0.12)")
            .set("flex-shrink", "0");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");

        // 2. Mitte: Titel, Autor/Metadaten, Genres & Verlag
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        VerticalLayout topInfo = new VerticalLayout();
        topInfo.setPadding(false);
        topInfo.setSpacing(false);

        Span titelSpan = new Span(buch.getTitel());
        titelSpan.getStyle()
            .set("font-family", "Georgia, 'Times New Roman', serif")
            .set("font-size", "1.2rem")
            .set("font-weight", "700")
            .set("color", TEXT_DARK);

        String autorenText = buch.getAutoren().isEmpty()
            ? "Unbekannter Autor"
            : buch.getAutoren().stream().map(Autor::getName).collect(Collectors.joining(", "));
        String seitenText = buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "Keine Seitenangabe";
        String verlagText = buch.getVerlag() != null ? buch.getVerlag().getName() : "";

        String metaLine = verlagText.isEmpty()
            ? autorenText + " · " + seitenText
            : autorenText + " · " + verlagText + " · " + seitenText;

        Span metaSpan = new Span(metaLine);
        metaSpan.getStyle()
            .set("color", ACCENT_BURGUNDY)
            .set("font-size", "0.88rem")
            .set("font-weight", "500")
            .set("margin-top", "0.2rem");

        String genresText = buch.getGenres().isEmpty()
            ? "Allgemein"
            : buch.getGenres().stream().map(Genre::getBezeichnung).collect(Collectors.joining(" · "));

        Paragraph descSpan = new Paragraph("Genres: " + genresText + " · ISBN: " + (buch.getIsbn() != null ? buch.getIsbn() : "-"));
        descSpan.getStyle()
            .set("color", TEXT_MUTED)
            .set("font-size", "0.9rem")
            .set("margin", "0.55rem 0 0 0");

        topInfo.add(titelSpan, metaSpan, descSpan);

        // Untere Info-Zeile (Stern-Icon + Platzhalter/ISBN-Info)
        HorizontalLayout bottomMeta = new HorizontalLayout();
        bottomMeta.setAlignItems(FlexComponent.Alignment.CENTER);
        bottomMeta.setSpacing(false);
        bottomMeta.getStyle().set("gap", "0.4rem").set("margin-top", "0.65rem");

        Icon star = VaadinIcon.STAR.create();
        star.setSize("15px");
        star.getStyle().set("color", "#D49B2A");

        Span ratingInfo = new Span("Im Katalog verfügbar");
        ratingInfo.getStyle().set("font-size", "0.85rem").set("color", TEXT_DARK);

        bottomMeta.add(star, ratingInfo);
        infoCol.add(topInfo, bottomMeta);

        // 3. Rechts: "Merken" oben, "Buch ansehen" unten
        VerticalLayout actionCol = new VerticalLayout();
        actionCol.setPadding(false);
        actionCol.setWidth("auto");
        actionCol.setAlignItems(FlexComponent.Alignment.END);
        actionCol.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        Button merkenBtn = new Button("Merken", VaadinIcon.BOOKMARK_O.create());
        merkenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        merkenBtn.getStyle()
            .set("color", TEXT_DARK)
            .set("font-size", "0.88rem")
            .set("cursor", "pointer");
        merkenBtn.addClickListener(e -> {
            merkenBtn.setIcon(VaadinIcon.BOOKMARK.create());
            merkenBtn.setText("Gemerkt");
            merkenBtn.getStyle().set("color", ACCENT_BURGUNDY);
            Notification.show("„" + buch.getTitel() + "“ auf deine Merkliste gesetzt.");
        });

        Button ansehenBtn = new Button("Buch ansehen", e -> openBookDetails(buch));
        ansehenBtn.getStyle()
            .set("background-color", "transparent")
            .set("color", TEXT_DARK)
            .set("border", "1px solid " + BORDER_COLOR)
            .set("border-radius", "8px")
            .set("font-size", "0.88rem")
            .set("cursor", "pointer");

        actionCol.add(merkenBtn, ansehenBtn);

        card.add(cover, infoCol, actionCol);
        card.setFlexGrow(1, infoCol);
        return card;
    }

    private void loadAvailableGenres() {
        List<String> genres = buchService.searchByTitel("").stream()
            .flatMap(b -> b.getGenres().stream())
            .map(Genre::getBezeichnung)
            .distinct()
            .sorted()
            .toList();
        genreFilter.setItems(genres);
    }

    private void updateList() {
        String query = searchField.getValue() != null ? searchField.getValue().trim() : "";
        String lowerQuery = query.toLowerCase();
        Set<String> selectedGenres = genreFilter.getValue();

        // Filtert nach Titel, Autor oder ISBN sowie nach den ausgewählten Genres
        List<Buch> filtered = buchService.searchByTitel("").stream()
            .filter(b -> lowerQuery.isEmpty()
                || (b.getTitel() != null && b.getTitel().toLowerCase().contains(lowerQuery))
                || (b.getIsbn() != null && b.getIsbn().toLowerCase().contains(lowerQuery))
                || b.getAutoren().stream().anyMatch(a -> a.getName().toLowerCase().contains(lowerQuery)))
            .filter(b -> selectedGenres.isEmpty()
                || b.getGenres().stream().map(Genre::getBezeichnung).anyMatch(selectedGenres::contains))
            .sorted(getCurrentComparator())
            .toList();

        cardsContainer.removeAll();
        filtered.forEach(buch -> cardsContainer.add(createBookCard(buch)));

        // Treffer-Texte aktualisieren
        if (query.isEmpty()) {
            resultCountLabel.setText(filtered.size() + " Bücher im Katalog");
        } else {
            resultCountLabel.setText(filtered.size() + " Bücher für „" + query + "“");
        }
        footerInfoLabel.setText("Alle " + filtered.size() + " Ergebnisse · Suche nach Titel, Autor oder ISBN.");
    }

    private Comparator<Buch> getCurrentComparator() {
        String sort = sortComboBox.getValue();
        if ("Titel (A–Z)".equals(sort)) {
            return Comparator.comparing(Buch::getTitel, String.CASE_INSENSITIVE_ORDER);
        } else if ("Seitenzahl (aufsteigend)".equals(sort)) {
            return Comparator.comparing(b -> b.getSeitenzahl() != null ? b.getSeitenzahl() : Integer.MAX_VALUE);
        } else if ("Seitenzahl (absteigend)".equals(sort)) {
            return Comparator.comparing((Buch b) -> b.getSeitenzahl() != null ? b.getSeitenzahl() : 0).reversed();
        }
        return (a, b) -> 0;
    }

    private void openBookDetails(Buch buch) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle(buch.getTitel());

        VerticalLayout content = new VerticalLayout();
        content.setPadding(false);
        content.add(
            new Span("ISBN: " + (buch.getIsbn() != null ? buch.getIsbn() : "-")),
            new Span("Verlag: " + (buch.getVerlag() != null ? buch.getVerlag().getName() : "-")),
            new Span("Seitenzahl: " + (buch.getSeitenzahl() != null ? buch.getSeitenzahl() : "-"))
        );

        Button closeBtn = new Button("Schließen", e -> dialog.close());
        dialog.getFooter().add(closeBtn);
        dialog.add(content);
        dialog.open();
    }

    private Hr createDivider() {
        Hr hr = new Hr();
        hr.getStyle()
            .set("margin", "0.25rem 0")
            .set("border-color", BORDER_COLOR);
        return hr;
    }
}