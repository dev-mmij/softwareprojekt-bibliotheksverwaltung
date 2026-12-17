package com.softwareprojekt.gruppe8.katalog.views.components.buchdetails;

import com.softwareprojekt.gruppe8.bibliothek.entity.Bibliothekseintrag;
import com.softwareprojekt.gruppe8.bibliothek.entity.Lesestatus;
import com.softwareprojekt.gruppe8.bibliothek.service.BibliothekService;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.views.AutorDetailsView;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

public class BuchDetailsCard extends HorizontalLayout {

    private final Buch buch;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private Long aktuellerEintragId;

    private final Span heroSterneSpan = new Span("☆☆☆☆☆");
    private final Span heroRatingTextSpan = new Span("Noch keine Bewertungen");

    public BuchDetailsCard(Buch buch,
                        Long aktuellerEintragId,
                        BibliothekService bibliothekService,
                        AuthenticatedUser authenticatedUser) {
        this.buch = buch;
        this.aktuellerEintragId = aktuellerEintragId;
        this.bibliothekService = bibliothekService;
        this.authenticatedUser = authenticatedUser;

        addClassNames("buchdetails-card", "buchdetails-hero");
        setWidthFull();
        setSpacing(true);

        add(createCoverComponent(), createInfoColumn());
    }

    public void updateRatingDisplay(Optional<Double> avgOpt, long count) {
        if (count == 0 || avgOpt.isEmpty()) {
            heroSterneSpan.setText("☆☆☆☆☆");
            heroRatingTextSpan.setText("Noch keine Bewertungen");
        } else {
            double avg = avgOpt.get();
            int gefuellteSterne = (int) Math.round(avg);
            heroSterneSpan.setText("★".repeat(gefuellteSterne) + "☆".repeat(5 - gefuellteSterne));
            String avgFormatted = String.format(Locale.GERMAN, "%.1f", avg);
            heroRatingTextSpan.setText(avgFormatted + " · " + count + (count == 1 ? " Bewertung" : " Bewertungen"));
        }
    }

    private Div createCoverComponent() {
        Div wrapper = new Div();
        wrapper.addClassName("buchdetails-cover");

        String autorTop = buch.getAutoren().stream().map(Autor::getName).findFirst().orElse("");
        Span topAutor = new Span(autorTop);
        topAutor.getStyle().set("font-size", "0.75rem").set("text-align", "center").set("opacity", "0.9");

        Span centerTitel = new Span(buch.getTitel());
        centerTitel.getStyle().set("font-size", "1.15rem").set("font-weight", "700")
                .set("text-align", "center").set("line-height", "1.25");

        String genreBottom = buch.getGenres().stream().map(Genre::getBezeichnung).findFirst().orElse("BUCH").toUpperCase();
        Span bottomGenre = new Span(genreBottom);
        bottomGenre.getStyle().set("font-size", "0.68rem").set("text-align", "center")
                .set("letter-spacing", "0.08em").set("opacity", "0.85");

        wrapper.add(topAutor, centerTitel, bottomGenre);

        if (buch.getIsbn() != null && !buch.getIsbn().isBlank()) {
            String coverUrl = "https://covers.openlibrary.org/b/isbn/" + buch.getIsbn().trim() + "-L.jpg?default=false";
            Image img = new Image(coverUrl, buch.getTitel());
            img.addClassName("buchdetails-cover__img");
            img.getElement().setAttribute("onerror", "this.style.display='none'");
            wrapper.add(img);
        }
        return wrapper;
    }

    private VerticalLayout createInfoColumn() {
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.getStyle().set("gap", "0.65rem");

        // Genre-Badges
        HorizontalLayout genreBadges = new HorizontalLayout();
        genreBadges.getStyle().set("gap", "0.5rem").set("flex-wrap", "wrap");
        for (Genre g : buch.getGenres()) {
            Span badge = new Span(g.getBezeichnung());
            badge.addClassName("buchdetails-genre-badge");
            genreBadges.add(badge);
        }

        H2 buchTitel = new H2(buch.getTitel());
        buchTitel.addClassName("buchdetails-book-title");

        String autorenText = buch.getAutoren().isEmpty()
                ? "Unbekannter Autor"
                : buch.getAutoren().stream().map(Autor::getName).collect(Collectors.joining(", "));

        HorizontalLayout autorLine = new HorizontalLayout();
        autorLine.setSpacing(false);
        autorLine.getStyle().set("gap", "0.35rem").set("font-size", "0.95rem").set("flex-wrap", "wrap");

        Span vonSpan = new Span("von");
        vonSpan.getStyle().set("color", "var(--readly-text-sekundaer)");
        autorLine.add(vonSpan);

        if (buch.getAutoren().isEmpty()) {
            Span unbekanntSpan = new Span("Unbekannter Autor");
            unbekanntSpan.getStyle().set("color", "var(--readly-primaer)").set("font-weight", "500");
            autorLine.add(unbekanntSpan);
        } else {
            List<Autor> autorenListe = new ArrayList<>(buch.getAutoren());
            for (int i = 0; i < autorenListe.size(); i++) {
                Autor autor = autorenListe.get(i);

                Span autorLink = new Span(autor.getName());
                autorLink.getStyle()
                        .set("color", "var(--readly-primaer)")
                        .set("font-weight", "500")
                        .set("cursor", "pointer")
                        .set("text-decoration", "underline");

                autorLink.addClickListener(e ->
                        UI.getCurrent().navigate(AutorDetailsView.class, autor.getId())
                );

                autorLine.add(autorLink);

                if (i < autorenListe.size() - 1) {
                    Span komma = new Span(",");
                    komma.getStyle().set("color", "var(--readly-primaer)").set("margin-right", "0.2rem");
                    autorLine.add(komma);
                }
            }
        }

        HorizontalLayout ratingRow = new HorizontalLayout(heroSterneSpan, heroRatingTextSpan);
        ratingRow.setAlignItems(Alignment.CENTER);
        ratingRow.getStyle().set("gap", "0.4rem").set("margin", "0.2rem 0");
        heroSterneSpan.getStyle().set("color", "#c59b27").set("font-size", "1.05rem");
        heroRatingTextSpan.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.85rem");

        Paragraph teaser = new Paragraph("Entdecke „" + buch.getTitel() + "“ von " + autorenText + ".");
        teaser.getStyle().set("margin", "0.25rem 0").set("color", "var(--readly-text)").set("font-size", "0.95rem");

        HorizontalLayout metaRow = new HorizontalLayout(
                createMetaItem("Umfang", buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "-"),
                createMetaItem("Sprache", buch.getSprache() != null ? buch.getSprache() : "Deutsch"),
                createMetaItem("ISBN", buch.getIsbn() != null ? buch.getIsbn() : "-"),
                createMetaItem("Verlag", buch.getVerlag() != null ? buch.getVerlag().getName() : "-")
        );
        metaRow.getStyle().set("gap", "2.25rem").set("margin", "0.5rem 0 0.75rem 0").set("flex-wrap", "wrap");

        infoCol.add(genreBadges, buchTitel, autorLine, ratingRow, teaser, metaRow, createActionButtons());
        return infoCol;
    }

    private VerticalLayout createMetaItem(String label, String wert) {
        VerticalLayout item = new VerticalLayout();
        item.setPadding(false);
        item.setSpacing(false);

        Span lbl = new Span(label);
        lbl.getStyle().set("font-size", "0.75rem").set("color", "var(--readly-text-sekundaer)");
        Span val = new Span(wert);
        val.getStyle().set("font-size", "0.9rem").set("font-weight", "600").set("color", "var(--readly-text)");

        item.add(lbl, val);
        return item;
    }

    private HorizontalLayout createActionButtons() {
        HorizontalLayout actions = new HorizontalLayout();
        actions.setAlignItems(Alignment.CENTER);
        actions.getStyle().set("gap", "0.75rem").set("flex-wrap", "wrap");

        boolean istGespeichert = aktuellerEintragId != null;
        Button bibliothekBtn = new Button(
                istGespeichert ? "In deiner Bibliothek" : "Zur Bibliothek hinzufügen",
                (istGespeichert ? VaadinIcon.CHECK : VaadinIcon.PLUS).create()
        );
        bibliothekBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        bibliothekBtn.addClassName("buchdetails-primary-btn");

        bibliothekBtn.addClickListener(e -> {
            User user = authenticatedUser.get().orElse(null);
            if (user == null) {
                Notification.show("Bitte melde dich an.");
                return;
            }
            if (aktuellerEintragId == null) {
                Bibliothekseintrag neu = bibliothekService.buchHinzufuegen(user, buch, Lesestatus.MOECHTE_ICH_LESEN);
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

        Button leseprobeBtn = new Button("Leseprobe lesen", VaadinIcon.BOOK.create(), e -> {
            if (buch.getLeseprobe() == null || buch.getLeseprobe().isBlank()) {
                Notification.show("Für dieses Buch ist aktuell keine Leseprobe hinterlegt.");
                return;
            }
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Leseprobe: " + buch.getTitel());
            dialog.setWidth("620px");

            Paragraph content = new Paragraph(buch.getLeseprobe());
            content.getStyle()
                    .set("white-space", "pre-wrap")
                    .set("line-height", "1.7")
                    .set("color", "var(--readly-text)");

            Button schliessenBtn = new Button("Schließen", ev -> dialog.close());
            schliessenBtn.addClassName("readly-dialog-cancel-btn");

            dialog.add(content);
            dialog.getFooter().add(schliessenBtn);
            dialog.open();
        });

        actions.add(bibliothekBtn, leseprobeBtn);
        return actions;
    }
}