package com.softwareprojekt.gruppe8.katalog.views.components.katalog;

import com.softwareprojekt.gruppe8.bewertung.dto.RatingSummaryDto;
import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.views.BuchDetailsView;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class BuchCard extends HorizontalLayout {

    private final Buch buch;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private final Map<Long, Long> buchIdZuEintragId;

    public BuchCard(Buch buch,
                    RatingSummaryDto ratingSummary,
                    Map<Long, Long> buchIdZuEintragId,
                    BibliothekService bibliothekService,
                    AuthenticatedUser authenticatedUser) {
        this(buch, ratingSummary, buchIdZuEintragId, bibliothekService, authenticatedUser, null);
    }

    public BuchCard(Buch buch,
                    RatingSummaryDto ratingSummary,
                    Map<Long, Long> buchIdZuEintragId,
                    BibliothekService bibliothekService,
                    AuthenticatedUser authenticatedUser,
                    Double relevanzScore) {
        this.buch = buch;
        this.buchIdZuEintragId = buchIdZuEintragId;
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;

        addClassName("buch-card");
        setWidthFull();
        setAlignItems(Alignment.STRETCH);

        VerticalLayout infoCol = buildInfoColumn(ratingSummary);

        if (relevanzScore != null && relevanzScore > 0) {
            String badgeText = relevanzScore >= 80
                    ? String.format("★ Top-Treffer (Score: %.0f)", relevanzScore)
                    : String.format("Relevanz-Score: %.0f", relevanzScore);

            Span scoreBadge = new Span(badgeText);
            scoreBadge.addClassName("buch-score-badge");
            if (relevanzScore >= 80) {
                scoreBadge.addClassName("top-treffer");
            }
            infoCol.add(scoreBadge);
        }

        add(buildCover(), infoCol, buildActionColumn());
        setFlexGrow(1, infoCol);
    }

    private Image buildCover() {
        Image cover = new Image(buch.getCoverUrl(), "Cover von " + buch.getTitel());
        cover.addClassName("buch-card__cover");
        cover.getElement().setAttribute("onerror", "this.src='/images/cover-placeholder.png'");
        return cover;
    }

    private VerticalLayout buildInfoColumn(RatingSummaryDto summary) {
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.setJustifyContentMode(JustifyContentMode.BETWEEN);

        VerticalLayout topInfo = new VerticalLayout();
        topInfo.setPadding(false);
        topInfo.setSpacing(false);

        Span titelSpan = new Span(buch.getTitel());
        titelSpan.addClassName("buch-card__title");

        String autoren = buch.getAutoren().isEmpty()
                ? "Unbekannter Autor"
                : buch.getAutoren().stream().map(Autor::getName).collect(Collectors.joining(", "));
        String seiten = buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "Keine Seitenangabe";
        String verlag = buch.getVerlag() != null ? buch.getVerlag().getName() : "";
        String metaLine = verlag.isEmpty()
                ? autoren + " · " + seiten
                : autoren + " · " + verlag + " · " + seiten;

        Span metaSpan = new Span(metaLine);
        metaSpan.addClassName("buch-card__meta");

        String genres = buch.getGenres().isEmpty()
                ? "Allgemein"
                : buch.getGenres().stream().map(Genre::getBezeichnung).collect(Collectors.joining(" · "));
        Paragraph descSpan = new Paragraph("Genres: " + genres + " · ISBN: " + (buch.getIsbn() != null ? buch.getIsbn() : "-"));
        descSpan.addClassName("buch-card__desc");

        topInfo.add(titelSpan, metaSpan, descSpan);
        infoCol.add(topInfo, buildRatingRow(summary));
        return infoCol;
    }

    private HorizontalLayout buildRatingRow(RatingSummaryDto summary) {
        HorizontalLayout bottomMeta = new HorizontalLayout();
        bottomMeta.setAlignItems(Alignment.CENTER);
        bottomMeta.setSpacing(false);
        bottomMeta.getStyle().set("gap", "0.4rem").set("margin-top", "0.65rem");

        long count = (summary != null) ? summary.ratingCount() : 0L;
        Double avg = (summary != null) ? summary.averageRating() : null;

        Icon star = (count > 0 ? VaadinIcon.STAR : VaadinIcon.STAR_O).create();
        star.setSize("15px");
        star.getStyle().set("color", count > 0 ? "#c59b27" : "var(--readly-akzent)");

        Span ratingInfo = new Span();
        ratingInfo.getStyle().set("font-size", "0.85rem");
        if (count == 0 || avg == null) {
            ratingInfo.setText("Keine Bewertungen vorhanden");
            ratingInfo.getStyle().set("color", "var(--readly-text-sekundaer)");
        } else {
            String formatted = String.format(Locale.GERMAN, "%.1f", avg);
            ratingInfo.setText(formatted + " (" + count + (count == 1 ? " Bewertung)" : " Bewertungen)"));
        }

        bottomMeta.add(star, ratingInfo);
        return bottomMeta;
    }

    private VerticalLayout buildActionColumn() {
        VerticalLayout actionCol = new VerticalLayout();
        actionCol.setPadding(false);
        actionCol.setWidth("auto");
        actionCol.setAlignItems(Alignment.END);
        actionCol.setJustifyContentMode(JustifyContentMode.BETWEEN);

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

        speichernBtn.addClickListener(e -> handleBookmarkClick(speichernBtn));

        Button ansehenBtn = new Button("Buch ansehen", e -> {
            if (buch.getIsbn() == null || buch.getIsbn().isBlank()) {
                Notification.show("Für dieses Buch ist keine ISBN hinterlegt.");
                return;
            }
            UI.getCurrent().navigate(BuchDetailsView.class, buch.getIsbn());
        });
        ansehenBtn.addClassName("buch-card__details-btn");

        actionCol.add(speichernBtn, ansehenBtn);
        return actionCol;
    }

    private void handleBookmarkClick(Button speichernBtn) {
        User aktuellerUser = authenticatedUser.get().orElse(null);
        if (aktuellerUser == null) {
            Notification.show("Bitte melde dich an, um Bücher zu speichern.");
            return;
        }

        Long eintragId = buchIdZuEintragId.get(buch.getId());
        if (eintragId == null) {
            Bibliothekseintrag neuerEintrag = bibliothekService.buchHinzufuegen(
                    aktuellerUser, buch, Lesestatus.MOECHTE_ICH_LESEN);
            buchIdZuEintragId.put(buch.getId(), neuerEintrag.getId());
            speichernBtn.setIcon(VaadinIcon.BOOKMARK.create());
            speichernBtn.setText("Gespeichert");
            speichernBtn.getStyle().set("color", "var(--readly-primaer)");
            Notification.show("„" + buch.getTitel() + "“ in deiner Bibliothek gespeichert.");
        } else {
            openRemoveDialog(aktuellerUser, eintragId, speichernBtn);
        }
    }

    private void openRemoveDialog(User user, Long eintragId, Button speichernBtn) {
        Dialog dialog = new Dialog();
        dialog.setHeaderTitle("Buch entfernen?");
        dialog.add("Soll das Buch aus deiner Bibliothek entfernt werden?");

        Button jaBtn = new Button("Ja", event -> {
            bibliothekService.buchEntfernen(user, eintragId);
            buchIdZuEintragId.remove(buch.getId());
            speichernBtn.setIcon(VaadinIcon.BOOKMARK_O.create());
            speichernBtn.setText("Speichern");
            speichernBtn.getStyle().set("color", "var(--readly-text)");
            Notification.show("„" + buch.getTitel() + "“ aus deiner Bibliothek entfernt.");
            dialog.close();
        });
        jaBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button neinBtn = new Button("Nein", event -> dialog.close());
        dialog.getFooter().add(jaBtn, neinBtn);
        dialog.open();
    }
}