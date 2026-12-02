package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.bewertung.service.RatingService;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser; // ggf. Paketpfad an eure AuthenticatedUser-Klasse anpassen
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;

import java.util.Optional;
import java.util.stream.Collectors;

@PageTitle("Buchdetails")
@Route(value = "katalog/buch", layout = MainLayout.class)
@PermitAll
public class BuchDetailsView extends VerticalLayout implements HasUrlParameter<String> {

    private final BuchRepository buchRepository;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private final RatingService ratingService;

    private Buch buch;
    private Long aktuellerEintragId;

    private final Div tabContentContainer = new Div();
    private final Span heroSterneSpan = new Span("☆☆☆☆☆");
    private final Span heroRatingTextSpan = new Span("Noch keine Bewertungen");
    private final Tab tabBewertungen = new Tab("Bewertungen (0)");

    public BuchDetailsView(BuchRepository buchRepository,
                        BibliothekService bibliothekService,
                        AuthenticatedUser authenticatedUser,
                        RatingService ratingService) {
        this.buchRepository = buchRepository;
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;
        this.ratingService = ratingService;

        setSizeFull();
        setSpacing(true);
        getStyle()
            .set("padding", "2rem 2.5rem")
            .set("overflow-y", "auto")
            .set("background-color", "var(--readly-hintergrund, #faf8f5)");
    }

    @Override
    public void setParameter(BeforeEvent event, String isbn) {
        removeAll();

        Optional<Buch> gefundenesBuch = buchRepository.findByIsbn(isbn);
        if (gefundenesBuch.isEmpty()) {
            add(new H2("Buch nicht gefunden"),
                new Button("Zurück zum Katalog", e -> UI.getCurrent().navigate(KatalogView.class)));
            return;
        }

        this.buch = gefundenesBuch.get();
        this.aktuellerEintragId = null;

        authenticatedUser.get().ifPresent(user ->
            bibliothekService.getBibliothek(user).stream()
                .filter(e -> e.getBuch().getId().equals(buch.getId()))
                .findFirst()
                .ifPresent(e -> this.aktuellerEintragId = e.getId())
        );

        updateRatingHeader();

        add(
            createTopBar(),
            createHeroCard(),
            createTabsSection()
        );
    }

    // ---------- 1. Header & Breadcrumb ----------
    private Component createTopBar() {
        VerticalLayout headerWrapper = new VerticalLayout();
        headerWrapper.setPadding(false);
        headerWrapper.setSpacing(false);
        headerWrapper.setWidthFull();

        HorizontalLayout titleRow = new HorizontalLayout();
        titleRow.setWidthFull();
        titleRow.setAlignItems(FlexComponent.Alignment.CENTER);
        titleRow.setJustifyContentMode(JustifyContentMode.BETWEEN);

        H1 title = new H1("Buchdetails");
        title.getStyle()
            .set("margin", "0")
            .set("font-size", "1.9rem")
            .set("color", "var(--readly-text)");

        Button teilenBtn = new Button("Teilen", VaadinIcon.SHARE.create(), e -> {
            UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText(window.location.href)");
            Notification.show("Link zum Buch in die Zwischenablage kopiert.");
        });
        teilenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        teilenBtn.getStyle()
            .set("color", "var(--readly-primaer)")
            .set("cursor", "pointer");

        titleRow.add(title, teilenBtn);

        // Breadcrumb: Katalog / Genre / Buchtitel
        HorizontalLayout breadcrumb = new HorizontalLayout();
        breadcrumb.setSpacing(false);
        breadcrumb.getStyle()
            .set("gap", "0.4rem")
            .set("margin-top", "0.25rem")
            .set("font-size", "0.88rem")
            .set("color", "var(--readly-text-sekundaer)");

        Anchor katalogLink = new Anchor("katalog", "Katalog");
        katalogLink.getStyle().set("color", "var(--readly-text-sekundaer)");

        String hauptGenre = buch.getGenres().stream()
            .map(Genre::getBezeichnung)
            .findFirst()
            .orElse("Allgemein");

        breadcrumb.add(
            katalogLink,
            new Span("/"),
            new Span(hauptGenre),
            new Span("/"),
            new Span(buch.getTitel())
        );

        headerWrapper.add(titleRow, breadcrumb);
        return headerWrapper;
    }

    // ---------- 2. Haupt-Karte (Cover + Metadaten + Aktionen) ----------
    private Component createHeroCard() {
        HorizontalLayout card = new HorizontalLayout();
        card.setWidthFull();
        card.setSpacing(true);
        card.getStyle()
            .set("background-color", "#ffffff")
            .set("border", "1px solid var(--readly-border, #e6e0d8)")
            .set("border-radius", "16px")
            .set("padding", "1.75rem")
            .set("gap", "2rem")
            .set("box-shadow", "0 2px 8px rgba(0,0,0,0.03)");

        // Linke Seite: Cover mit Fallback
        Div coverBox = createCoverComponent();

        // Rechte Seite: Genres, Titel, Autor, Sterne, Teaser, Metadaten-Zeile, Buttons
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.getStyle().set("gap", "0.65rem");

        // Genre-Badges
        HorizontalLayout genreBadges = new HorizontalLayout();
        genreBadges.getStyle().set("gap", "0.5rem").set("flex-wrap", "wrap");
        for (Genre g : buch.getGenres()) {
            Span badge = new Span(g.getBezeichnung());
            badge.getStyle()
                .set("background-color", "var(--readly-primaer-hell, #f4e6e6)")
                .set("color", "var(--readly-primaer)")
                .set("padding", "0.2rem 0.65rem")
                .set("border-radius", "999px")
                .set("font-size", "0.78rem")
                .set("font-weight", "600");
            genreBadges.add(badge);
        }

        // Titel & Autor
        H2 buchTitel = new H2(buch.getTitel());
        buchTitel.getStyle()
            .set("margin", "0.15rem 0 0 0")
            .set("font-size", "1.75rem")
            .set("color", "var(--readly-text)");

        String autorenText = buch.getAutoren().isEmpty()
            ? "Unbekannter Autor"
            : buch.getAutoren().stream().map(Autor::getName).collect(Collectors.joining(", "));

        HorizontalLayout autorLine = new HorizontalLayout();
        autorLine.setSpacing(false);
        autorLine.getStyle().set("gap", "0.35rem").set("font-size", "0.95rem");
        Span vonSpan = new Span("von");
        vonSpan.getStyle().set("color", "var(--readly-text-sekundaer)");
        Span autorSpan = new Span(autorenText);
        autorSpan.getStyle().set("color", "var(--readly-primaer)").set("font-weight", "500");
        autorLine.add(vonSpan, autorSpan);

        // Bewertungs-Zeile
        HorizontalLayout ratingRow = new HorizontalLayout();
        ratingRow.setAlignItems(FlexComponent.Alignment.CENTER);
        ratingRow.getStyle().set("gap", "0.4rem").set("margin", "0.2rem 0");

        heroSterneSpan.getStyle().set("color", "#c59b27").set("font-size", "1.05rem");
        heroRatingTextSpan.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.85rem");

        ratingRow.add(heroSterneSpan, heroRatingTextSpan);

        // Kurzbeschreibung / Teaser
        Paragraph teaser = new Paragraph(
            "Entdecke „" + buch.getTitel() + "“ von " + autorenText + "."
        );
        teaser.getStyle()
            .set("margin", "0.25rem 0")
            .set("color", "var(--readly-text)")
            .set("font-size", "0.95rem");

        // Metadaten-Leiste (Umfang, Sprache, ISBN, Verlag)
        HorizontalLayout metaRow = new HorizontalLayout();
        metaRow.getStyle()
            .set("gap", "2.25rem")
            .set("margin", "0.5rem 0 0.75rem 0")
            .set("flex-wrap", "wrap");

        metaRow.add(
            createMetaItem("Umfang", buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "-"),
            createMetaItem("Sprache", "Deutsch"),
            createMetaItem("ISBN", buch.getIsbn() != null ? buch.getIsbn() : "-"),
            createMetaItem("Verlag", buch.getVerlag() != null ? buch.getVerlag().getName() : "-")
        );

        // Aktions-Buttons
        HorizontalLayout actionRow = createActionButtons();

        infoCol.add(genreBadges, buchTitel, autorLine, ratingRow, teaser, metaRow, actionRow);
        card.add(coverBox, infoCol);
        return card;
    }

    private Div createCoverComponent() {
        Div wrapper = new Div();
        wrapper.getStyle()
            .set("width", "190px")
            .set("min-width", "190px")
            .set("height", "280px")
            .set("border-radius", "10px")
            .set("overflow", "hidden")
            .set("background-color", "var(--readly-primaer)")
            .set("display", "flex")
            .set("flex-direction", "column")
            .set("justify-content", "space-between")
            .set("padding", "1.1rem")
            .set("color", "#ffffff")
            .set("position", "relative");

        // Fallback-Inhalt (wie im Screenshot, falls OpenLibrary kein Cover hat)
        String autorTop = buch.getAutoren().stream().map(Autor::getName).findFirst().orElse("");
        Span topAutor = new Span(autorTop);
        topAutor.getStyle().set("font-size", "0.75rem").set("text-align", "center").set("opacity", "0.9");

        Span centerTitel = new Span(buch.getTitel());
        centerTitel.getStyle()
            .set("font-size", "1.15rem")
            .set("font-weight", "700")
            .set("text-align", "center")
            .set("line-height", "1.25");

        String genreBottom = buch.getGenres().stream().map(Genre::getBezeichnung).findFirst().orElse("BUCH").toUpperCase();
        Span bottomGenre = new Span(genreBottom);
        bottomGenre.getStyle().set("font-size", "0.68rem").set("text-align", "center").set("letter-spacing", "0.08em").set("opacity", "0.85");

        wrapper.add(topAutor, centerTitel, bottomGenre);

        if (buch.getIsbn() != null && !buch.getIsbn().isBlank()) {
            String coverUrl = "https://covers.openlibrary.org/b/isbn/" + buch.getIsbn().trim() + "-L.jpg?default=false";
            Image img = new Image(coverUrl, buch.getTitel());
            img.getStyle()
                .set("position", "absolute")
                .set("inset", "0")
                .set("width", "100%")
                .set("height", "100%")
                .set("object-fit", "cover");
            img.getElement().setAttribute("onerror", "this.style.display='none'");
            wrapper.add(img);
        }

        return wrapper;
    }

    private VerticalLayout createMetaItem(String label, String wert) {
        VerticalLayout item = new VerticalLayout();
        item.setPadding(false);
        item.setSpacing(false);

        Span lbl = new Span(label);
        lbl.getStyle()
            .set("font-size", "0.75rem")
            .set("color", "var(--readly-text-sekundaer)");

        Span val = new Span(wert);
        val.getStyle()
            .set("font-size", "0.9rem")
            .set("font-weight", "600")
            .set("color", "var(--readly-text)");

        item.add(lbl, val);
        return item;
    }

    private HorizontalLayout createActionButtons() {
        HorizontalLayout actions = new HorizontalLayout();
        actions.setAlignItems(FlexComponent.Alignment.CENTER);
        actions.getStyle().set("gap", "0.75rem").set("flex-wrap", "wrap");

        boolean istGespeichert = aktuellerEintragId != null;

        Button bibliothekBtn = new Button(
            istGespeichert ? "In deiner Bibliothek" : "Zur Bibliothek hinzufügen",
            (istGespeichert ? VaadinIcon.CHECK : VaadinIcon.PLUS).create()
        );
        bibliothekBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        bibliothekBtn.getStyle()
            .set("background-color", "var(--readly-primaer)")
            .set("color", "#ffffff")
            .set("border-radius", "8px")
            .set("cursor", "pointer");

        bibliothekBtn.addClickListener(e -> {
            User user = authenticatedUser.get().orElse(null);
            if (user == null) {
                Notification.show("Bitte melde dich an.");
                return;
            }
            if (aktuellerEintragId == null) {
                Bibliothekseintrag neu = bibliothekService.buchHinzufuegen(
                    user, buch, Lesestatus.MOECHTE_ICH_LESEN
                );
                aktuellerEintragId = neu.getId();
                bibliothekBtn.setText("In deiner Bibliothek");
                bibliothekBtn.setIcon(VaadinIcon.CHECK.create());
                Notification.show("„" + buch.getTitel() + "“ zur Bibliothek hinzugefügt.");
            } else {
                bibliothekService.buchEntfernen(user, aktuellerEintragId);
                aktuellerEintragId = null;
                bibliothekBtn.setText("Zur Bibliothek hinzufügen");
                bibliothekBtn.setIcon(VaadinIcon.PLUS.create());
                Notification.show("„" + buch.getTitel() + "“ aus deiner Bibliothek entfernt.");
            }
        });

        Button leseprobeBtn = new Button("Leseprobe lesen", VaadinIcon.BOOK.create(), e ->
            Notification.show("Für dieses Buch ist aktuell keine Leseprobe hinterlegt.")
        );
        leseprobeBtn.getStyle()
            .set("background-color", "#ffffff")
            .set("color", "var(--readly-text)")
            .set("border", "1px solid var(--readly-border, #d8d0c5)")
            .set("border-radius", "8px")
            .set("cursor", "pointer");

        actions.add(bibliothekBtn, leseprobeBtn);
        return actions;
    }

    // ---------- 3. Reiter: Über das Buch | Bewertungen | Kommentare ----------
    private Component createTabsSection() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setWidthFull();
        wrapper.getStyle().set("margin-top", "0.5rem");

        Tab tabUeber = new Tab("Über das Buch");
        Tab tabKommentare = new Tab("Kommentare (0)");

        Tabs tabs = new Tabs(tabUeber, tabBewertungen, tabKommentare);
        tabs.setWidthFull();

        tabContentContainer.setWidthFull();
        tabContentContainer.getStyle().set("margin-top", "1rem");

        // Initialen Tab anzeigen
        tabContentContainer.add(createUeberDasBuchContent());

        tabs.addSelectedChangeListener(event -> {
            tabContentContainer.removeAll();
            Tab selected = event.getSelectedTab();
            if (selected.equals(tabUeber)) {
                tabContentContainer.add(createUeberDasBuchContent());
            } else if (selected.equals(tabBewertungen)) {
                tabContentContainer.add(createBewertungenContent());
            } else if (selected.equals(tabKommentare)) {
                tabContentContainer.add(createKommentareContent());
            }
        });

        wrapper.add(tabs, tabContentContainer);
        return wrapper;
    }

    private Component createUeberDasBuchContent() {
        HorizontalLayout grid = new HorizontalLayout();
        grid.setWidthFull();
        grid.getStyle().set("gap", "1.5rem").set("align-items", "stretch");

        // Linke Karte: Beschreibung & Details
        VerticalLayout beschreibungCard = createWhiteCard();
        beschreibungCard.getStyle().set("flex", "2");

        H3 headline = new H3("Über „" + buch.getTitel() + "“");
        headline.getStyle().set("margin", "0 0 0.5rem 0").set("color", "var(--readly-text)");

        Paragraph text = new Paragraph(
            "Ausführliche Buchbeschreibung folgt. Dieses Werk umfasst "
            + (buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "mehrere Kapitel")
            + " und ist im Verlag "
            + (buch.getVerlag() != null ? buch.getVerlag().getName() : "Unbekannt")
            + " erschienen."
        );
        text.getStyle().set("color", "var(--readly-text)").set("line-height", "1.6");

        Span footerMeta = new Span(
            "Ausgabe: Gebunden · ISBN " + (buch.getIsbn() != null ? buch.getIsbn() : "-")
        );
        footerMeta.getStyle()
            .set("color", "var(--readly-text-sekundaer)")
            .set("font-size", "0.85rem")
            .set("margin-top", "auto");

        beschreibungCard.add(headline, text, footerMeta);

        // Rechte Karte: Aus der Lesegemeinschaft
        VerticalLayout communityCard = createWhiteCard();
        communityCard.getStyle().set("flex", "1");

        H3 communityTitle = new H3("Aus der Lesegemeinschaft");
        communityTitle.getStyle().set("margin", "0 0 0.5rem 0").set("color", "var(--readly-text)");

        Paragraph communityHint = new Paragraph(
            "Noch keine Stimmen aus der Lesegemeinschaft vorhanden. Teile als Erste oder Erster deinen Eindruck im Reiter „Bewertungen“ oder „Kommentare“."
        );
        communityHint.getStyle()
            .set("color", "var(--readly-text-sekundaer)")
            .set("font-size", "0.9rem")
            .set("line-height", "1.5");

        communityCard.add(communityTitle, communityHint);

        grid.add(beschreibungCard, communityCard);
        return grid;
    }

    private Component createBewertungenContent() {
        VerticalLayout card = createWhiteCard();
        card.setWidthFull();
        refreshBewertungen(card);
        return card;
    }

    private void refreshBewertungen(VerticalLayout card) {
        card.removeAll();

        updateRatingHeader();
        Long buchId = buch.getId();
        Optional<Double> avgOpt = ratingService.getAverageRating(buchId);
        long count = ratingService.getRatingCount(buchId);
        Optional<Integer> ownStarsOpt = ratingService.getOwnStars(buchId);

        H3 headline = new H3("Bewertungen");
        headline.getStyle().set("margin", "0 0 0.5rem 0").set("color", "var(--readly-text)");

        // 1. Gesamtdurchschnitt anzeigen
        Paragraph statsInfo = new Paragraph();
        statsInfo.getStyle().set("color", "var(--readly-text-sekundaer)").set("margin", "0 0 1rem 0");

        if (count == 0 || avgOpt.isEmpty()) {
            statsInfo.setText("Für dieses Buch wurden noch keine Bewertungen abgegeben.");
        } else {
            String avgFormatted = String.format(java.util.Locale.GERMAN, "%.1f", avgOpt.get());
            statsInfo.setText("Durchschnitt: ★ " + avgFormatted + " von 5 (" + count
                    + (count == 1 ? " Bewertung)" : " Bewertungen)"));
        }

        // 2. Eigene Bewertung abgeben / ändern (1–5 Sterne)
        Span eigeneLabel = new Span(
            ownStarsOpt.isPresent()
                ? "Deine Bewertung (" + ownStarsOpt.get() + " von 5 Sternen) – klicken zum Ändern:"
                : "Deine Bewertung abgeben:"
        );
        eigeneLabel.getStyle()
            .set("font-weight", "600")
            .set("font-size", "0.92rem")
            .set("color", "var(--readly-text)");

        HorizontalLayout sterneRow = new HorizontalLayout();
        sterneRow.setAlignItems(FlexComponent.Alignment.CENTER);
        sterneRow.getStyle().set("gap", "0.25rem").set("margin", "0.25rem 0 0.75rem 0");

        int aktuelleSterne = ownStarsOpt.orElse(0);

        for (int i = 1; i <= 5; i++) {
            final int sternWert = i;
            boolean ausgewaehlt = sternWert <= aktuelleSterne;

            Button sternBtn = new Button(ausgewaehlt ? "★" : "☆");
            sternBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
            sternBtn.getStyle()
                .set("font-size", "1.75rem")
                .set("color", ausgewaehlt ? "#c59b27" : "var(--readly-text-sekundaer)")
                .set("cursor", "pointer")
                .set("padding", "0 0.15rem");

            sternBtn.addClickListener(e -> {
                try {
                    ratingService.saveRating(buchId, sternWert);
                    Notification.show("Bewertung (" + sternWert + " Sterne) gespeichert.");
                    refreshBewertungen(card);
                } catch (Exception ex) {
                    Notification.show(ex.getMessage() != null ? ex.getMessage() : "Bewertung konnte nicht gespeichert werden.");
                }
            });

            sterneRow.add(sternBtn);
        }

        card.add(headline, statsInfo, eigeneLabel, sterneRow);

        // 3. Eigene Bewertung löschen (nur anzeigen, wenn bereits bewertet)
        if (ownStarsOpt.isPresent()) {
            Button loeschenBtn = new Button("Eigene Bewertung löschen", VaadinIcon.TRASH.create(), e -> {
                try {
                    ratingService.deleteOwnRating(buchId);
                    Notification.show("Deine Bewertung wurde gelöscht.");
                    refreshBewertungen(card);
                } catch (Exception ex) {
                    Notification.show(ex.getMessage() != null ? ex.getMessage() : "Fehler beim Löschen.");
                }
            });
            loeschenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR);
            loeschenBtn.getStyle().set("cursor", "pointer");
            card.add(loeschenBtn);
        }
    }

    private void updateRatingHeader() {
        Long buchId = buch.getId();
        Optional<Double> avgOpt = ratingService.getAverageRating(buchId);
        long count = ratingService.getRatingCount(buchId);

        tabBewertungen.setLabel("Bewertungen (" + count + ")");

        if (count == 0 || avgOpt.isEmpty()) {
            heroSterneSpan.setText("☆☆☆☆☆");
            heroRatingTextSpan.setText("Noch keine Bewertungen");
        } else {
            double avg = avgOpt.get();
            int gefuellteSterne = (int) Math.round(avg);
            String sterneText = "★".repeat(gefuellteSterne) + "☆".repeat(5 - gefuellteSterne);
            String avgFormatted = String.format(java.util.Locale.GERMAN, "%.1f", avg);

            heroSterneSpan.setText(sterneText);
            heroRatingTextSpan.setText(avgFormatted + " · " + count
                    + (count == 1 ? " Bewertung" : " Bewertungen"));
        }
    }

    private Component createKommentareContent() {
        VerticalLayout card = createWhiteCard();
        card.setWidthFull();

        H3 headline = new H3("Kommentare & Diskussion");
        headline.getStyle().set("margin", "0 0 0.5rem 0");

        TextArea kommentarFeld = new TextArea();
        kommentarFeld.setPlaceholder("Schreibe einen Kommentar zu diesem Buch ...");
        kommentarFeld.setWidthFull();
        kommentarFeld.setMinHeight("100px");

        Button postenBtn = new Button("Kommentar veröffentlichen", VaadinIcon.COMMENT.create(), e -> {
            if (kommentarFeld.isEmpty()) {
                Notification.show("Bitte gib zuerst einen Text ein.");
                return;
            }
            Notification.show("Kommentar-Speicherung wird als Nächstes mit der Datenbank verbunden.");
            kommentarFeld.clear();
        });
        postenBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        postenBtn.getStyle()
            .set("background-color", "var(--readly-primaer)")
            .set("color", "#ffffff");

        Paragraph emptyHinweis = new Paragraph("Noch keine Kommentare vorhanden.");
        emptyHinweis.getStyle()
            .set("color", "var(--readly-text-sekundaer)")
            .set("margin-top", "1rem");

        card.add(headline, kommentarFeld, postenBtn, emptyHinweis);
        return card;
    }

    private VerticalLayout createWhiteCard() {
        VerticalLayout card = new VerticalLayout();
        card.getStyle()
            .set("background-color", "#ffffff")
            .set("border", "1px solid var(--readly-border, #e6e0d8)")
            .set("border-radius", "16px")
            .set("padding", "1.5rem")
            .set("box-shadow", "0 2px 8px rgba(0,0,0,0.03)");
        return card;
    }
}