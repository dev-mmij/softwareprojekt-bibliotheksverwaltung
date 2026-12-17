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
import com.vaadin.flow.component.dependency.StyleSheet;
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

/**
 * Hero-Card auf der Buchdetailseite.
 * Zeigt das Buchcover (mit textbasiertem Fallback), Titel, Genres, verlinkte Autoren,
 * die aktuelle Durchschnittsbewertung, zentrale Metadaten sowie die Aktionen
 * „Zur Bibliothek hinzufügen / entfernen“ und „Leseprobe lesen“.
 * 
 * @author Marco Mijatovic
 */

@StyleSheet("./styles/katalog/components/buchdetails/buch-details-card.css") 
public class BuchDetailsCard extends HorizontalLayout {

    private final Buch buch;
    private final BibliothekService bibliothekService;
    private final AuthenticatedUser authenticatedUser;
    private Long aktuellerEintragId;

    private final Span heroSterneSpan = new Span("☆☆☆☆☆");
    private final Span heroRatingTextSpan = new Span("Noch keine Bewertungen");

    /**
     * Erstellt die Detailkarte für ein Buch.
     *
     * @param buch               die darzustellende {@link Buch}-Entität
     * @param aktuellerEintragId ID des zugehörigen Bibliothekseintrags des Nutzers (oder {@code null}, falls nicht gespeichert)
     * @param bibliothekService  Service zum Hinzufügen und Entfernen aus der persönlichen Bibliothek
     * @param authenticatedUser  Zugriff auf den aktuell angemeldeten Nutzer
     */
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

    /**
     * Aktualisiert die Sterne- und Textanzeige der Durchschnittsbewertung im Kopfbereich.
     *
     * @param avgOpt Durchschnittswert (1.0 bis 5.0) oder leer, falls keine Bewertungen vorliegen
     * @param count  Gesamtanzahl der abgegebenen Bewertungen
     */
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

    /**
     * Erstellt den Cover-Container inklusive Fallback-Text (Autor, Titel, Genre) und
     * bindet das Cover über {@link Buch#getCoverUrl()} ein (erst lokal, dann Open Library API).
     *
     * @return {@link Div} mit dem fertigen Cover-Element
     */
    private Div createCoverComponent() {
        Div wrapper = new Div();
        wrapper.addClassName("buchdetails-cover");

        String autorTop = buch.getAutoren().stream().map(Autor::getName).findFirst().orElse("");
        Span topAutor = new Span(autorTop);
        topAutor.addClassName("buchdetails-cover__autor");

        Span centerTitel = new Span(buch.getTitel());
        centerTitel.addClassName("buchdetails-cover__titel");

        String genreBottom = buch.getGenres().stream().map(Genre::getBezeichnung).findFirst().orElse("BUCH").toUpperCase();
        Span bottomGenre = new Span(genreBottom);
        bottomGenre.addClassName("buchdetails-cover__genre");

        Image img = new Image(buch.getCoverUrl(), buch.getTitel());
        img.addClassName("buchdetails-cover__img");
        // Bild ausblenden, falls Open Library 404 liefert (dann bleibt die Fallback-Karte sichtbar)
        img.getElement().setAttribute("onerror", "this.style.display='none'");

        wrapper.add(topAutor, centerTitel, bottomGenre, img);
        return wrapper;
    }

    /**
     * Erstellt die rechte Informationsspalte mit Genre-Badges, Titel, verlinkten Autoren,
     * Bewertung, Kurz-Teaser, Metadaten-Zeile und den Aktionsbuttons.
     *
     * @return {@link VerticalLayout} als Informationsspalte
     */
    private VerticalLayout createInfoColumn() {
        VerticalLayout infoCol = new VerticalLayout();
        infoCol.setPadding(false);
        infoCol.setSpacing(false);
        infoCol.addClassName("buchdetails-info-col");

        // Genre-Badges aufbauen
        HorizontalLayout genreBadges = new HorizontalLayout();
        genreBadges.addClassName("buchdetails-genre-badges");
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

        // Autorenzeile mit klickbaren Links zu den jeweiligen Autorenseiten
        HorizontalLayout autorLine = new HorizontalLayout();
        autorLine.setSpacing(false);
        autorLine.addClassName("buchdetails-autor-line");

        Span vonSpan = new Span("von");
        vonSpan.addClassName("buchdetails-autor-line__von");
        autorLine.add(vonSpan);

        if (buch.getAutoren().isEmpty()) {
            Span unbekanntSpan = new Span("Unbekannter Autor");
            unbekanntSpan.addClassName("buchdetails-autor-line__unbekannt");
            autorLine.add(unbekanntSpan);
        } else {
            List<Autor> autorenListe = new ArrayList<>(buch.getAutoren());
            for (int i = 0; i < autorenListe.size(); i++) {
                Autor autor = autorenListe.get(i);

                Span autorLink = new Span(autor.getName());
                autorLink.addClassName("buchdetails-autor-line__link");
                autorLink.addClickListener(e ->
                        UI.getCurrent().navigate(AutorDetailsView.class, autor.getId())
                );
                autorLine.add(autorLink);

                if (i < autorenListe.size() - 1) {
                    Span komma = new Span(",");
                    komma.addClassName("buchdetails-autor-line__komma");
                    autorLine.add(komma);
                }
            }
        }

        // Bewertungszeile im Hero-Bereich
        HorizontalLayout ratingRow = new HorizontalLayout(heroSterneSpan, heroRatingTextSpan);
        ratingRow.setAlignItems(Alignment.CENTER);
        ratingRow.addClassName("buchdetails-rating-row");
        heroSterneSpan.addClassName("buchdetails-rating-row__sterne");
        heroRatingTextSpan.addClassName("buchdetails-rating-row__text");

        Paragraph teaser = new Paragraph("Entdecke „" + buch.getTitel() + "“ von " + autorenText + ".");
        teaser.addClassName("buchdetails-teaser");

        // Metadaten-Zeile (Umfang, Sprache, ISBN, Verlag)
        HorizontalLayout metaRow = new HorizontalLayout(
                createMetaItem("Umfang", buch.getSeitenzahl() != null ? buch.getSeitenzahl() + " Seiten" : "-"),
                createMetaItem("Sprache", buch.getSprache() != null ? buch.getSprache() : "Deutsch"),
                createMetaItem("ISBN", buch.getIsbn() != null ? buch.getIsbn() : "-"),
                createMetaItem("Verlag", buch.getVerlag() != null ? buch.getVerlag().getName() : "-")
        );
        metaRow.addClassName("buchdetails-meta-row");

        infoCol.add(genreBadges, buchTitel, autorLine, ratingRow, teaser, metaRow, createActionButtons());
        return infoCol;
    }

    /**
     * Hilfsmethode zum Erstellen eines einzelnen Metadaten-Eintrags (Label über Wert).
     *
     * @param label Beschriftung (z. B. „Umfang“)
     * @param wert  anzuzeigender Wert (z. B. „320 Seiten“)
     * @return {@link VerticalLayout} für den Metadaten-Block
     */
    private VerticalLayout createMetaItem(String label, String wert) {
        VerticalLayout item = new VerticalLayout();
        item.setPadding(false);
        item.setSpacing(false);

        Span lbl = new Span(label);
        lbl.addClassName("buchdetails-meta-item__label");
        Span val = new Span(wert);
        val.addClassName("buchdetails-meta-item__value");

        item.add(lbl, val);
        return item;
    }

    /**
     * Erzeugt die Aktionsbuttons für die persönliche Bibliothek (Toggle) sowie
     * zum Öffnen des Leseprobe-Dialogs.
     *
     * @return {@link HorizontalLayout} mit beiden Buttons
     */
    private HorizontalLayout createActionButtons() {
        HorizontalLayout actions = new HorizontalLayout();
        actions.setAlignItems(Alignment.CENTER);
        actions.addClassName("buchdetails-actions");

        boolean istGespeichert = aktuellerEintragId != null;
        Button bibliothekBtn = new Button(
                istGespeichert ? "In deiner Bibliothek" : "Zur Bibliothek hinzufügen",
                (istGespeichert ? VaadinIcon.CHECK : VaadinIcon.PLUS).create()
        );
        bibliothekBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        bibliothekBtn.addClassName("buchdetails-primary-btn");

        // Toggle: Buch zur Bibliothek hinzufügen oder bestehenden Eintrag wieder entfernen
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

        // Leseprobe in einem Dialog anzeigen, sofern eine hinterlegt ist
        Button leseprobeBtn = new Button("Leseprobe lesen", VaadinIcon.BOOK.create(), e -> {
            if (buch.getLeseprobe() == null || buch.getLeseprobe().isBlank()) {
                Notification.show("Für dieses Buch ist aktuell keine Leseprobe hinterlegt.");
                return;
            }
            Dialog dialog = new Dialog();
            dialog.setHeaderTitle("Leseprobe: " + buch.getTitel());
            dialog.setWidth("620px");

            Paragraph content = new Paragraph(buch.getLeseprobe());
            content.addClassName("buchdetails-leseprobe-content");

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