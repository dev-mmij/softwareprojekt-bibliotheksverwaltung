package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.bewertung.service.RatingService;
import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.checkbox.CheckboxGroup;
import com.vaadin.flow.component.checkbox.CheckboxGroupVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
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
import com.vaadin.flow.component.UI;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;


import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@PageTitle("Buchkatalog")
@Route(value = "katalog", layout = MainLayout.class)
@Menu(title = "Katalog", order = 4, icon = LineAwesomeIconUrl.SEARCH_SOLID)
@PermitAll
public class KatalogView extends VerticalLayout {

    private final List<Buch> alleBuecher;
    private final Map<Long, Long> buchIdZuEintragId = new HashMap<>();
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private final Map<Long, RatingSummaryDto> ratingSummaries;

    private final TextField searchField = new TextField();
    private final CheckboxGroup<String> genreFilter = new CheckboxGroup<>();
    private final ComboBox<String> spracheFilter = new ComboBox<>("Sprache");
    private final ComboBox<String> bewertungFilter = new ComboBox<>("Bewertung");
    private final Checkbox leseprobeFilter = new Checkbox("Nur mit Leseprobe");
    private final ComboBox<String> sortComboBox = new ComboBox<>();

    private final Span resultCountLabel = new Span();
    private final Span footerInfoLabel = new Span();
    private final VerticalLayout cardsContainer = new VerticalLayout();

    public KatalogView(BuchService buchService,
                    BibliothekService bibliothekService,
                    AuthenticatedUser authenticatedUser,
                    RatingService ratingService) {
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;
        this.alleBuecher = buchService.searchByTitel("");
        this.ratingSummaries = ratingService.getAllRatingSummaries().stream()
            .collect(Collectors.toMap(
                    RatingSummaryDto::buchId,
                    summary -> summary
            ));

        authenticatedUser.get().ifPresent(user -> {
            for (Bibliothekseintrag eintrag : bibliothekService.getBibliothek(user)) {
                buchIdZuEintragId.put(eintrag.getBuch().getId(), eintrag.getId());
            }
        });

        setSizeFull();
        setSpacing(true);
        // Hintergrund kommt bereits über body { background: var(--readly-hintergrund); }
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
            .set("font-family", "var(--readly-schrift-ueberschrift)")
            .set("font-size", "2.1rem")
            .set("color", "var(--readly-text)");

        Paragraph subtitle = new Paragraph("Finde Geschichten, die zu dir passen. Und solche, die dich überraschen.");
        subtitle.getStyle()
            .set("margin", "0.35rem 0 0 0")
            .set("color", "var(--readly-text-sekundaer)")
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
            .set("--vaadin-input-field-background", "var(--readly-flaeche)")
            .set("--vaadin-input-field-border-width", "1px")
            .set("--vaadin-input-field-border-color", "var(--readly-rahmen)")
            .set("--vaadin-input-field-border-radius", "10px");
        searchField.addValueChangeListener(e -> updateList());

        // Übernimmt --lumo-primary-color (= var(--readly-primaer)) automatisch
        Button searchButton = new Button("Suchen", e -> updateList());
        searchButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        searchButton.getStyle()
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
            .set("background-color", "var(--readly-flaeche)")
            .set("border", "1px solid var(--readly-rahmen)")
            .set("border-radius", "14px")
            .set("box-shadow", "0 2px 8px rgba(43, 36, 32, 0.04)");

        HorizontalLayout filterHeader = new HorizontalLayout();
        filterHeader.setWidthFull();
        filterHeader.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        filterHeader.setAlignItems(FlexComponent.Alignment.CENTER);

        H3 filterTitle = new H3("Filter");
        filterTitle.getStyle()
            .set("margin", "0")
            .set("font-family", "var(--readly-schrift-ueberschrift)")
            .set("font-size", "1.15rem")
            .set("color", "var(--readly-text)");

        Icon slidersIcon = VaadinIcon.SLIDERS.create();
        slidersIcon.setSize("18px");
        slidersIcon.getStyle().set("color", "var(--readly-primaer)");

        filterHeader.add(filterTitle, slidersIcon);

        genreFilter.setLabel("Genre");
        genreFilter.addThemeVariants(CheckboxGroupVariant.LUMO_VERTICAL);
        genreFilter.addValueChangeListener(e -> updateList());

        spracheFilter.setItems("Alle Sprachen", "Deutsch", "Englisch");
        spracheFilter.setValue("Alle Sprachen");
        spracheFilter.setWidthFull();
        spracheFilter.addValueChangeListener(e -> updateList());

        bewertungFilter.setItems("Alle Bewertungen", "Ab 4,5 Sterne", "Ab 4,0 Sterne");
        bewertungFilter.setValue("Alle Bewertungen");
        bewertungFilter.setWidthFull();
        bewertungFilter.addValueChangeListener(e -> updateList());

        leseprobeFilter.addValueChangeListener(e -> updateList());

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

        HorizontalLayout topBar = new HorizontalLayout();
        topBar.setWidthFull();
        topBar.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);
        topBar.setAlignItems(FlexComponent.Alignment.CENTER);

        resultCountLabel.getStyle()
            .set("font-weight", "600")
            .set("color", "var(--readly-text)")
            .set("font-size", "0.95rem");

        sortComboBox.setItems("Relevanz", "Titel (A–Z)", "Seitenzahl (aufsteigend)", "Seitenzahl (absteigend)");
        sortComboBox.setValue("Relevanz");
        sortComboBox.setWidth("200px");
        sortComboBox.getStyle().set("--vaadin-input-field-background", "var(--readly-flaeche)");
        sortComboBox.addValueChangeListener(e -> updateList());

        topBar.add(resultCountLabel, sortComboBox);

        cardsContainer.setPadding(false);
        cardsContainer.setSpacing(true);
        cardsContainer.setWidthFull();

        footerInfoLabel.getStyle()
            .set("color", "var(--readly-text-sekundaer)")
            .set("font-size", "0.85rem")
            .set("margin-top", "0.5rem");

        rightColumn.add(topBar, cardsContainer, footerInfoLabel);
        return rightColumn;
    }

    private Component createBookCard(Buch buch) {
        HorizontalLayout card = new HorizontalLayout();
        card.setWidthFull();
        card.setAlignItems(FlexComponent.Alignment.STRETCH);
        card.getStyle()
            .set("background-color", "var(--readly-flaeche)")
            .set("border", "1px solid var(--readly-rahmen)")
            .set("border-radius", "14px")
            .set("padding", "1.1rem 1.35rem")
            .set("gap", "1.25rem")
            .set("box-shadow", "0 2px 6px rgba(43, 36, 32, 0.03)");

        // 1. Links: Buchcover
        Image cover = new Image(buch.getCoverUrl(), "Cover von " + buch.getTitel());
        cover.setWidth("88px");
        cover.setHeight("132px");
        cover.getStyle()
            .set("object-fit", "cover")
            .set("border-radius", "6px")
            .set("box-shadow", "0 3px 8px rgba(43, 36, 32, 0.12)")
            .set("flex-shrink", "0");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");

        // 2. Mitte: Titel, Autor/Verlag/Seiten & Genres
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        VerticalLayout topInfo = new VerticalLayout();
        topInfo.setPadding(false);
        topInfo.setSpacing(false);

        Span titelSpan = new Span(buch.getTitel());
        titelSpan.getStyle()
            .set("font-family", "var(--readly-schrift-ueberschrift)")
            .set("font-size", "1.2rem")
            .set("font-weight", "700")
            .set("color", "var(--readly-text)");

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
            .set("color", "var(--readly-primaer)")
            .set("font-size", "0.88rem")
            .set("font-weight", "500")
            .set("margin-top", "0.2rem");

        String genresText = buch.getGenres().isEmpty()
            ? "Allgemein"
            : buch.getGenres().stream().map(Genre::getBezeichnung).collect(Collectors.joining(" · "));

        Paragraph descSpan = new Paragraph("Genres: " + genresText + " · ISBN: " + (buch.getIsbn() != null ? buch.getIsbn() : "-"));
        descSpan.getStyle()
            .set("color", "var(--readly-text-sekundaer)")
            .set("font-size", "0.9rem")
            .set("margin", "0.55rem 0 0 0");

        topInfo.add(titelSpan, metaSpan, descSpan);

        // Untere Info-Zeile (--readly-akzent)
        HorizontalLayout bottomMeta = new HorizontalLayout();
        bottomMeta.setAlignItems(FlexComponent.Alignment.CENTER);
        bottomMeta.setSpacing(false);
        bottomMeta.getStyle().set("gap", "0.4rem").set("margin-top", "0.65rem");

        RatingSummaryDto summary = ratingSummaries.get(buch.getId());
        long ratingCount = (summary != null) ? summary.ratingCount() : 0L;
        Double avgRating = (summary != null) ? summary.averageRating() : null;

        Icon star = (ratingCount > 0 ? VaadinIcon.STAR : VaadinIcon.STAR_O).create();
        star.setSize("15px");
        star.getStyle().set("color", ratingCount > 0 ? "#c59b27" : "var(--readly-akzent)");

        Span ratingInfo = new Span();
        ratingInfo.getStyle().set("font-size", "0.85rem").set("color", "var(--readly-text)");

        if (ratingCount == 0 || avgRating == null) {
            ratingInfo.setText("Keine Bewertungen vorhanden");
            ratingInfo.getStyle().set("color", "var(--readly-text-sekundaer)");
        } else {
            String avgFormatted = String.format(java.util.Locale.GERMAN, "%.1f", avgRating);
            ratingInfo.setText(avgFormatted + " (" + ratingCount
                    + (ratingCount == 1 ? " Bewertung)" : " Bewertungen)"));
        }

        bottomMeta.add(star, ratingInfo);
        infoCol.add(topInfo, bottomMeta);

        // 3. Rechts: Aktionen
        VerticalLayout actionCol = new VerticalLayout();
        actionCol.setPadding(false);
        actionCol.setWidth("auto");
        actionCol.setAlignItems(FlexComponent.Alignment.END);
        actionCol.setJustifyContentMode(FlexComponent.JustifyContentMode.BETWEEN);

        boolean istGespeichert = buchIdZuEintragId.containsKey(buch.getId());

        Button speichernBtn = new Button(
            istGespeichert ? "Gespeichert" : "Speichern",
            (istGespeichert ? VaadinIcon.BOOKMARK : VaadinIcon.BOOKMARK_O).create()
        );
        speichernBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        speichernBtn.getStyle()
            .set("color", istGespeichert ? "var(--readly-primaer)" : "var(--readly-text)")
            .set("font-size", "0.88rem")
            .set("cursor", "pointer");

        speichernBtn.addClickListener(e -> {
            User aktuellerUser = authenticatedUser.get().orElse(null);
            if (aktuellerUser == null) {
                Notification.show("Bitte melde dich an, um Bücher zu speichern.");
                return;
            }

            Long eintragId = buchIdZuEintragId.get(buch.getId());

            if (eintragId == null) {
                // Fall 1: Buch für den eingeloggten User speichern
                Bibliothekseintrag neuerEintrag = bibliothekService.buchHinzufuegen(
                    aktuellerUser, buch, Lesestatus.MOECHTE_ICH_LESEN
                );
                buchIdZuEintragId.put(buch.getId(), neuerEintrag.getId());

                speichernBtn.setIcon(VaadinIcon.BOOKMARK.create());
                speichernBtn.setText("Gespeichert");
                speichernBtn.getStyle().set("color", "var(--readly-primaer)");
                Notification.show("„" + buch.getTitel() + "“ in deiner Bibliothek gespeichert.");
            } else {
                // Fall 2: Pop-up zum Entfernen öffnen
                Dialog dialog = new Dialog();
                dialog.setHeaderTitle("Buch entfernen?");
                dialog.add("Soll das Buch aus deiner Bibliothek entfernt werden?");

                Button jaBtn = new Button("Ja", event -> {
                    bibliothekService.buchEntfernen(aktuellerUser, eintragId);
                    buchIdZuEintragId.remove(buch.getId());

                    speichernBtn.setIcon(VaadinIcon.BOOKMARK_O.create());
                    speichernBtn.setText("Speichern");
                    speichernBtn.getStyle().set("color", "var(--readly-text)");
                    Notification.show("„" + buch.getTitel() + "“ aus deiner Bibliothek entfernt.");
                    dialog.close();
                });
                jaBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
                jaBtn.getStyle()
                    .set("background-color", "var(--readly-primaer)")
                    .set("color", "#ffffff")
                    .set("min-width", "5.5rem")
                    .set("cursor", "pointer");

                Button neinBtn = new Button("Nein", event -> dialog.close());
                neinBtn.getStyle()
                    .set("background-color", "transparent")
                    .set("color", "var(--readly-text)")
                    .set("border", "1px solid var(--readly-border, #d0d0d0)")
                    .set("min-width", "5.5rem")
                    .set("cursor", "pointer");

                dialog.getFooter().add(jaBtn, neinBtn);
                dialog.open();
            }
        });

        Button ansehenBtn = new Button("Buch ansehen", e -> openBookDetails(buch));
        ansehenBtn.getStyle()
            .set("background-color", "transparent")
            .set("color", "var(--readly-text)")
            .set("border", "1px solid var(--readly-rahmen)")
            .set("border-radius", "8px")
            .set("font-size", "0.88rem")
            .set("cursor", "pointer");

        actionCol.add(speichernBtn, ansehenBtn);

        card.add(cover, infoCol, actionCol);
        card.setFlexGrow(1, infoCol);
        return card;
    }

    private void loadAvailableGenres() {
        List<String> genres = alleBuecher.stream()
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

        List<Buch> filtered = alleBuecher.stream()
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
        if (buch.getIsbn() == null || buch.getIsbn().isBlank()) {
            Notification.show("Für dieses Buch ist keine ISBN hinterlegt.");
            return;
        }
        UI.getCurrent().navigate(BuchDetailsView.class, buch.getIsbn());
    }

    private Hr createDivider() {
        Hr hr = new Hr();
        hr.getStyle()
            .set("margin", "0.25rem 0")
            .set("border-color", "var(--readly-rahmen)");
        return hr;
    }
}