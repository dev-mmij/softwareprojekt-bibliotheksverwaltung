package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.bewertung.service.RatingService;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.katalog.service.KatalogSuchAlgorithmus;
import com.softwareprojekt.gruppe8.katalog.views.components.katalog.BuchCard;
import com.softwareprojekt.gruppe8.katalog.views.components.katalog.KatalogFilterSidebar;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Hauptansicht des Buchkatalogs
 * Bietet eine Volltextsuche (Titel, Autor, ISBN) über KatalogSuchAlgorithmus,
 * eine Filter-Seitenleiste (KatalogFilterSidebar), verschiedene Sortieroptionen
 * sowie eine Ergebnisliste aus BuchCard-Objekten.
 * 
 * @author Marco Mijatovic
 */
@PageTitle("Buchkatalog")
@Route(value = "katalog", layout = MainLayout.class)
@Menu(title = "Katalog", order = 4, icon = LineAwesomeIconUrl.SEARCH_SOLID)
@StyleSheet("styles/katalog/katalog.css")
@AnonymousAllowed
public class KatalogView extends VerticalLayout {

    private final List<Buch> alleBuecher;
    private final Map<Long, Long> buchIdZuEintragId = new HashMap<>();
    private final Map<Long, RatingSummaryDto> ratingSummaries;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private final KatalogSuchAlgorithmus suchAlgorithmus;

    private final TextField searchField = new TextField();
    private final ComboBox<String> sortComboBox = new ComboBox<>();
    private final Span resultCountLabel = new Span();
    private final Span footerInfoLabel = new Span();
    private final VerticalLayout cardsContainer = new VerticalLayout();
    private final KatalogFilterSidebar filterSidebar;

    /**
     * Erstellt die Katalog-View, lädt initial alle Bücher, Bewertungszusammenfassungen
     * sowie die bereits gespeicherten Bibliothekseinträge
     * und baut Header, Suchleiste und Hauptbereich auf.
     *
     * @param buchService       Service zum Laden aller Bücher
     * @param bibliothekService Service zum Abfragen und Ändern der persönlichen Bibliothek
     * @param authenticatedUser Zugriff auf den aktuell angemeldeten Nutzer
     * @param ratingService     Service zum Laden der Bewertungszusammenfassungen
     * @param suchAlgorithmus   Algorithmus zum Filtern, Bewerten (Score) und Sortieren der Suchergebnisse
     */
    public KatalogView(BuchService buchService,
                        BibliothekService bibliothekService,
                        AuthenticatedUser authenticatedUser,
                        RatingService ratingService,
                        KatalogSuchAlgorithmus suchAlgorithmus) {
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;
        this.suchAlgorithmus = suchAlgorithmus;
        this.alleBuecher = buchService.findAllBuecher();
        this.ratingSummaries = ratingService.getAllRatingSummaries().stream()
                .collect(Collectors.toMap(RatingSummaryDto::buchId, s -> s));

        // Bereits gespeicherte Bücher des angemeldeten Nutzers für den Bookmark-Status zwischenspeichern
        authenticatedUser.get().ifPresent(user ->
                bibliothekService.getBibliothek(user)
                        .forEach(e -> buchIdZuEintragId.put(e.getBuch().getId(), e.getId())));

        List<String> genres = alleBuecher.stream()
                .flatMap(b -> b.getGenres().stream())
                .map(Genre::getBezeichnung)
                .distinct().sorted().toList();

        this.filterSidebar = new KatalogFilterSidebar(genres, this::updateList, () -> {
            searchField.clear();
            sortComboBox.setValue("Relevanz");
            updateList();
        });

        addClassName("katalog-view");
        setSizeFull();
        setSpacing(true);

        add(createHeader(), createSearchBar(), createMainContent());
        updateList();
    }

    // Erstellt den Kopfbereich mit Seitentitel und Untertitel
    private Component createHeader() {
        VerticalLayout header = new VerticalLayout();
        header.addClassName("katalog-header");
        header.setPadding(false);
        header.setSpacing(false);

        H1 title = new H1("Buch suchen");
        title.addClassName("katalog-title");

        Paragraph subtitle = new Paragraph("Finde Geschichten, die zu dir passen. Und solche, die dich überraschen.");
        subtitle.addClassName("katalog-subtitle");

        header.add(title, subtitle);
        return header;
    }

    /**
     * Erstellt die Suchzeile mit Eingabefeld (inkl. Lazy-ValueChange und Löschen-Button)
     * sowie dem expliziten „Suchen“-Button.
     *
     * @return Suchleisten-Komponente
     */
    private Component createSearchBar() {
        searchField.setPlaceholder("Titel, Autor oder ISBN suchen...");
        searchField.setPrefixComponent(VaadinIcon.SEARCH.create());
        searchField.setClearButtonVisible(true);
        searchField.setValueChangeMode(ValueChangeMode.LAZY);
        searchField.setMinWidth("200px");
        searchField.addClassName("katalog-search-field");
        searchField.addValueChangeListener(e -> updateList());

        Button searchButton = new Button("Suchen", e -> updateList());
        searchButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        searchButton.addClassName("katalog-search-btn");

        HorizontalLayout row = new HorizontalLayout(searchField, searchButton);
        row.setWidthFull();
        row.getStyle().set("flex-wrap", "wrap");
        row.setAlignItems(Alignment.CENTER);
        row.setFlexGrow(1, searchField);
        return row;
    }

    /**
     * Erstellt das Hauptlayout aus Filter-Seitenleiste (links) und Ergebnisbereich (rechts).
     *
     * @return Hauptbereichs-Komponente
     */
    private Component createMainContent() {
        HorizontalLayout layout = new HorizontalLayout();
        layout.addClassName("katalog-main");
        layout.setWidthFull();
        layout.setAlignItems(Alignment.START);

        Component resultsArea = createResultsArea();
        layout.add(filterSidebar, resultsArea);
        layout.setFlexGrow(1, resultsArea);
        return layout;
    }

    /**
     * Erstellt den rechten Ergebnisbereich mit Trefferzähler, Sortier-Dropdown,
     * Buchkarten-Container und Footer-Hinweis.
     *
     * @return Ergebnisbereichs-Komponente
     */
    private Component createResultsArea() {
        sortComboBox.setItems("Relevanz", "Titel (A–Z)", "Seitenzahl (aufsteigend)", "Seitenzahl (absteigend)");
        sortComboBox.setValue("Relevanz");
        sortComboBox.setWidth("200px");
        sortComboBox.addValueChangeListener(e -> updateList());

        HorizontalLayout topBar = new HorizontalLayout(resultCountLabel, sortComboBox);
        topBar.setWidthFull();
        topBar.getStyle().set("flex-wrap", "wrap").set("gap", "0.75rem");
        topBar.setJustifyContentMode(JustifyContentMode.BETWEEN);
        topBar.setAlignItems(Alignment.CENTER);

        cardsContainer.setPadding(false);
        cardsContainer.setSpacing(true);
        cardsContainer.setWidthFull();

        VerticalLayout rightColumn = new VerticalLayout(topBar, cardsContainer, footerInfoLabel);
        rightColumn.setPadding(false);
        rightColumn.setSpacing(true);
        rightColumn.setWidthFull();
        return rightColumn;
    }

    /**
     * Führt die Suche, Filterung und Sortierung über KatalogSuchAlgorithmus aus,
     * baut alle BuchCard-Objekte neu auf und aktualisiert
     * Trefferzähler sowie Footer-Informationen.
     */
    private void updateList() {
        String query = searchField.getValue() != null ? searchField.getValue().trim() : "";
        List<KatalogSuchAlgorithmus.SuchErgebnis> ergebnisse = suchAlgorithmus.sucheUndBewerte(
                alleBuecher,
                query,
                filterSidebar.getSelectedGenres(),
                filterSidebar.getSelectedSprache(),
                filterSidebar.getSelectedBewertung(),
                filterSidebar.isNurMitLeseprobe(),
                ratingSummaries,
                sortComboBox.getValue()
        );

        boolean hasQuery = !query.isEmpty();
        cardsContainer.removeAll();
        // Relevanz-Score nur anzeigen, wenn tatsächlich ein Suchbegriff eingegeben wurde
        ergebnisse.forEach(res -> cardsContainer.add(
                new BuchCard(
                        res.buch(),
                        ratingSummaries.get(res.buch().getId()),
                        buchIdZuEintragId,
                        bibliothekService,
                        authenticatedUser,
                        hasQuery ? res.score() : null
                )
        ));

        resultCountLabel.setText(query.isEmpty()
                ? ergebnisse.size() + " Bücher im Katalog"
                : ergebnisse.size() + " Bücher für „" + query + "“");
        footerInfoLabel.setText("Alle " + ergebnisse.size() + " Ergebnisse · Suche nach Titel, Autor oder ISBN.");
    }
}