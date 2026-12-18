package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.bewertung.dto.CommentDto;
import com.softwareprojekt.gruppe8.bewertung.service.CommentLikeService;
import com.softwareprojekt.gruppe8.bewertung.service.CommentService;
import com.softwareprojekt.gruppe8.bewertung.service.RatingService;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.views.components.buchdetails.BuchBewertungenTab;
import com.softwareprojekt.gruppe8.katalog.views.components.buchdetails.BuchDetailsCard;
import com.softwareprojekt.gruppe8.katalog.views.components.buchdetails.BuchKommentareTab;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import org.springframework.data.domain.Page;

import java.util.Optional;

/**
 * Detailansicht für ein einzelnes Buch (Route: {@code /katalog/buch/{isbn}}).
 * Zeigt Breadcrumb, Teilen-Button, {@link BuchDetailsCard} sowie einen Tab-Bereich
 * mit Beschreibung/Community-Vorschau, Bewertungen und Kommentaren.
 * 
 * @author Marco Mijatovic
 */
@PageTitle("Buchdetails")
@Route(value = "katalog/buch", layout = MainLayout.class)
@StyleSheet("styles/katalog/buchdetails.css")
@AnonymousAllowed
public class BuchDetailsView extends VerticalLayout implements HasUrlParameter<String> {

    private final BuchRepository buchRepository;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private final RatingService ratingService;
    private final CommentService commentService;
    private final CommentLikeService commentLikeService;

    private Buch buch;
    private BuchDetailsCard detailsCard;
    private final Div tabContentContainer = new Div();
    private final Tab tabBewertungen = new Tab("Bewertungen (0)");
    private final Tab tabKommentare = new Tab("Kommentare (0)");

    public BuchDetailsView(BuchRepository buchRepository,
                            BibliothekService bibliothekService,
                            AuthenticatedUser authenticatedUser,
                            RatingService ratingService,
                            CommentService commentService,
                            CommentLikeService commentLikeService) {
        this.buchRepository = buchRepository;
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;
        this.ratingService = ratingService;
        this.commentService = commentService;
        this.commentLikeService = commentLikeService;

        addClassName("buchdetails-view");
        setSizeFull();
        setSpacing(true);
    }

    /**
     * Lädt das Buch anhand der übergebenen ISBN aus der URL und baut die gesamte View auf.
     * Zeigt einen Hinweis mit Zurück-Button, falls kein Buch gefunden wurde.
     */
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
        // Prüfen, ob das Buch bereits in der Bibliothek des angemeldeten Nutzers liegt
        Long aktuellerEintragId = authenticatedUser.get()
                .flatMap(user -> bibliothekService.getBibliothek(user).stream()
                        .filter(e -> e.getBuch().getId().equals(buch.getId()))
                        .findFirst()
                        .map(e -> e.getId()))
                .orElse(null);

        this.detailsCard = new BuchDetailsCard(buch, aktuellerEintragId, bibliothekService, authenticatedUser);
        refreshRatingSummary();

        long commentCount = commentService.getCommentsForDisplay(buch.getId(), 0, 1).getTotalElements();
        tabKommentare.setLabel("Kommentare (" + commentCount + ")");

        add(createTopBar(), detailsCard, createTabsSection());
    }

    // Aktualisiert die Bewertungsanzahl im Tab-Label sowie die Anzeige in der BuchDetailsCard
    private void refreshRatingSummary() {
        Long buchId = buch.getId();
        Optional<Double> avgOpt = ratingService.getAverageRating(buchId);
        long count = ratingService.getRatingCount(buchId);

        tabBewertungen.setLabel("Bewertungen (" + count + ")");
        if (detailsCard != null) {
            detailsCard.updateRatingDisplay(avgOpt, count);
        }
    }

    // Erstellt den Kopfbereich mit Seitentitel, Teilen-Button (kopiert die URL) und Navigation
    private Component createTopBar() {
        VerticalLayout headerWrapper = new VerticalLayout();
        headerWrapper.setPadding(false);
        headerWrapper.setSpacing(false);
        headerWrapper.setWidthFull();

        HorizontalLayout titleRow = new HorizontalLayout();
        titleRow.setWidthFull();
        titleRow.setAlignItems(Alignment.CENTER);
        titleRow.setJustifyContentMode(JustifyContentMode.BETWEEN);

        H1 title = new H1("Buchdetails");
        title.addClassName("buchdetails-title");

        Button teilenBtn = new Button("Teilen", VaadinIcon.SHARE.create(), e -> {
            UI.getCurrent().getPage().executeJs("navigator.clipboard.writeText(window.location.href)");
            Notification.show("Link zum Buch in die Zwischenablage kopiert.");
        });
        teilenBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        teilenBtn.addClassName("buchdetails-share-btn");

        titleRow.add(title, teilenBtn);

        HorizontalLayout breadcrumb = new HorizontalLayout();
        breadcrumb.addClassName("buchdetails-breadcrumb");
        breadcrumb.setSpacing(false);

        String hauptGenre = buch.getGenres().stream()
                .map(Genre::getBezeichnung)
                .findFirst()
                .orElse("Allgemein");

        breadcrumb.add(
                new Anchor("katalog", "Katalog"),
                new Span("/"),
                new Span(hauptGenre),
                new Span("/"),
                new Span(buch.getTitel())
        );

        headerWrapper.add(titleRow, breadcrumb);
        return headerWrapper;
    }

    /**
     * Erstellt den Tab-Bereich („Über das Buch“, „Bewertungen“, „Kommentare“)
     * und tauscht den Inhalt des Containers bei Tab-Wechsel dynamisch aus
     */
    private Component createTabsSection() {
        VerticalLayout wrapper = new VerticalLayout();
        wrapper.setPadding(false);
        wrapper.setWidthFull();
        wrapper.addClassName("buchdetails-tabs-wrapper");

        Tab tabUeber = new Tab("Über das Buch");
        Tabs tabs = new Tabs(tabUeber, tabBewertungen, tabKommentare);
        tabs.setWidthFull();

        tabContentContainer.setWidthFull();
        tabContentContainer.addClassName("buchdetails-tab-content");
        tabContentContainer.add(createUeberDasBuchContent());

        tabs.addSelectedChangeListener(event -> {
            tabContentContainer.removeAll();
            Tab selected = event.getSelectedTab();
            if (selected.equals(tabUeber)) {
                tabContentContainer.add(createUeberDasBuchContent());
            } else if (selected.equals(tabBewertungen)) {
                tabContentContainer.add(new BuchBewertungenTab(
                        buch.getId(), ratingService, this::refreshRatingSummary));
            } else if (selected.equals(tabKommentare)) {
                tabContentContainer.add(new BuchKommentareTab(
                        buch.getId(), commentService, commentLikeService,
                        total -> tabKommentare.setLabel("Kommentare (" + total + ")")));
            }
        });

        wrapper.add(tabs, tabContentContainer);
        return wrapper;
    }

    /**
     * Erstellt den Inhalt des Tabs „Über das Buch“ mit Buchbeschreibung
     * und einer kompakten Vorschau-Card "aus der Lesegemeinschaft"
     */
    private Component createUeberDasBuchContent() {
        HorizontalLayout grid = new HorizontalLayout();
        grid.setWidthFull();
        grid.addClassName("buchdetails-about-grid");

        // Linke Card: Buchbeschreibung
        VerticalLayout beschreibungCard = new VerticalLayout();
        beschreibungCard.addClassNames("buchdetails-card", "buchdetails-beschreibung-card");

        H3 headline = new H3("Über „" + buch.getTitel() + "“");
        headline.addClassName("buchdetails-about-headline");

        String beschreibungText = (buch.getBeschreibung() != null && !buch.getBeschreibung().isBlank())
                ? buch.getBeschreibung()
                : "Für dieses Buch ist noch keine Beschreibung hinterlegt.";
        Paragraph text = new Paragraph(beschreibungText);
        text.addClassName("buchdetails-about-text");

        Span footerMeta = new Span("Ausgabe: Gebunden · ISBN " + (buch.getIsbn() != null ? buch.getIsbn() : "-"));
        footerMeta.addClassName("buchdetails-about-footer");
        beschreibungCard.add(headline, text, footerMeta);

        // Rechte Card: Zusammenfassung aus Bewertungen & neuestem Kommentar
        VerticalLayout communityCard = new VerticalLayout();
        communityCard.addClassNames("buchdetails-card", "buchdetails-community-card");

        H3 communityTitle = new H3("Aus der Lesegemeinschaft");
        communityTitle.addClassName("community-card-title");
        communityCard.add(communityTitle);

        Optional<Double> avgRating = ratingService.getAverageRating(buch.getId());
        long ratingCount = ratingService.getRatingCount(buch.getId());
        Page<CommentDto> commentsPage = commentService.getCommentsForDisplay(buch.getId(), 0, 1);

        if (ratingCount == 0 && commentsPage.isEmpty()) {
            Paragraph communityHint = new Paragraph(
                    "Noch keine Stimmen aus der Lesegemeinschaft vorhanden. Teile als Erste oder Erster deinen Eindruck im Reiter „Bewertungen“ oder „Kommentare“."
            );
            communityHint.addClassName("community-hint");
            communityCard.add(communityHint);
        } else {
            if (ratingCount > 0 && avgRating.isPresent()) {
                Span ratingSummary = new Span(String.format(
                        "★ %.1f / 5 (%d %s)",
                        avgRating.get(),
                        ratingCount,
                        ratingCount == 1 ? "Bewertung" : "Bewertungen"
                ));
                ratingSummary.addClassName("community-rating-summary");
                communityCard.add(ratingSummary);
            }

            if (!commentsPage.isEmpty()) {
                CommentDto letzterKommentar = commentsPage.getContent().get(0);
                Paragraph quote = new Paragraph("„" + letzterKommentar.text() + "“");
                quote.addClassName("community-quote");

                long totalComments = commentsPage.getTotalElements();
                Span meta = new Span("— " + letzterKommentar.authorName()
                        + " • " + totalComments + (totalComments == 1 ? " Kommentar" : " Kommentare"));
                meta.addClassName("community-meta");

                communityCard.add(quote, meta);
            }
        }

        grid.add(beschreibungCard, communityCard);
        return grid;
    }
}