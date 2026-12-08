package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.Actor;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.AnnouncementEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.BookInfo;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentLikeEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.RatingEntry;
import com.softwareprojekt.gruppe8.katalog.views.BuchDetailsView;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import java.io.ByteArrayInputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Stellt einen einzelnen Eintrag des Newsfeeds dar: Bewertung, Kommentar, Like oder
 * Ankündigung.
 *
 * @author Moritz Rohla
 */

public class FeedEintrag extends Div {

    static final String BURGUNDER = "#7A2E3A";
    static final String TEXT = "var(--readly-text, #252525)";
    static final String SEKUNDAER = "var(--readly-text-sekundaer, #626262)";
    static final String FLAECHE = "var(--readly-flaeche, #FFFFFF)";
    static final String RAHMEN = "var(--readly-rahmen, #D8D8D8)";

    private static final DateTimeFormatter ZEITFORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy, HH:mm z", Locale.GERMAN)
            .withZone(ZoneId.of("Europe/Berlin"));

    public FeedEintrag(FeedEntryDto eintrag, boolean letzterEintrag) {
        getElement().setAttribute("role", "article");
        getStyle().set("padding", "clamp(16px, 3vw, 24px)").set("box-sizing", "border-box");
        if (!letzterEintrag) {
            getStyle().set("border-bottom", "1px solid " + RAHMEN);
        }

        String zeit = ZEITFORMAT.format(eintrag.createdAt());
        switch (eintrag) {
            case AnnouncementEntry ankuendigung -> zeigeAnkuendigung(ankuendigung, zeit);
            case RatingEntry bewertung -> zeigeAktivitaet(bewertung.actor(),
                    "hat ein Buch bewertet", zeit,
                    erstelleBuchbereich(bewertung.book(), erstelleSterne(bewertung.stars())));
            case CommentEntry kommentar -> zeigeAktivitaet(kommentar.actor(),
                    "hat einen Kommentar geschrieben", zeit,
                    erstelleBuchbereich(kommentar.book(), erstelleKommentar(kommentar.text())));
            case CommentLikeEntry like -> zeigeAktivitaet(like.actor(),
                    "gefällt der Kommentar von " + like.commentAuthorName(), zeit,
                    erstelleLikeInhalt(like));
        }
    }

    private void zeigeAnkuendigung(AnnouncementEntry ankuendigung, String zeit) {
        Span titel = new Span(ankuendigung.title());
        titel.getStyle().set("font-weight", "600").set("color", TEXT)
                .set("line-height", "1.5").set("min-width", "0").set("overflow-wrap", "anywhere");
        Paragraph inhalt = erstelleKommentar(ankuendigung.text());
        inhalt.getStyle().set("margin-top", "10px");

        getStyle().set("min-width", "0");
        add(erstelleKopfzeile(titel, zeit), inhalt);
    }

    private void zeigeAktivitaet(Actor actor, String aktion, String zeit, Component inhalt) {
        Span nutzername = new Span(actor.name());
        nutzername.getStyle().set("font-weight", "600").set("color", TEXT);
        Div beschreibung = new Div(nutzername, new Span(" " + aktion));
        beschreibung.getStyle().set("color", SEKUNDAER).set("line-height", "1.5")
                .set("min-width", "0").set("overflow-wrap", "anywhere");

        Div hauptinhalt = new Div(erstelleKopfzeile(beschreibung, zeit), inhalt);
        hauptinhalt.getStyle().set("min-width", "0");

        getStyle().set("display", "grid")
                .set("grid-template-columns", "clamp(32px, 7vw, 44px) minmax(0, 1fr)")
                .set("gap", "clamp(10px, 2vw, 18px)").set("align-items", "start");
        add(erstelleAvatar(actor), hauptinhalt);
    }

    private Avatar erstelleAvatar(Actor actor) {
        Avatar avatar = new Avatar(actor.name());
        byte[] profilbild = actor.profilbild();
        if (profilbild != null && profilbild.length > 0) {
            avatar.setImageHandler(DownloadHandler.fromInputStream(event ->
                    new DownloadResponse(new ByteArrayInputStream(profilbild),
                            "profilbild-" + actor.id(), null, profilbild.length)));
        }
        avatar.setWidth("100%");
        avatar.getStyle().set("height", "auto").set("aspect-ratio", "1");
        avatar.getElement().setAttribute("aria-hidden", "true");
        return avatar;
    }

    private Div erstelleKopfzeile(Component links, String zeit) {
        Span zeitangabe = new Span(zeit);
        zeitangabe.getStyle().set("color", SEKUNDAER).set("font-size", "0.8rem")
                .set("white-space", "nowrap");
        Div kopfzeile = new Div(links, zeitangabe);
        kopfzeile.getStyle().set("display", "flex").set("justify-content", "space-between")
                .set("align-items", "baseline").set("flex-wrap", "wrap").set("gap", "4px 16px");
        return kopfzeile;
    }

    private Div erstelleBuchbereich(BookInfo buch, Component details) {
        Div beschreibung = new Div(erstelleBuchtitel(buch.titel(), buch.isbn()), details);
        beschreibung.getStyle().set("min-width", "0");
        Div bereich = new Div(erstelleVerlinktesCover(buch), beschreibung);
        bereich.getStyle().set("display", "grid")
                .set("grid-template-columns", "clamp(56px, 14vw, 82px) minmax(0, 1fr)")
                .set("gap", "clamp(12px, 3vw, 20px)").set("align-items", "start")
                .set("margin-top", "14px");
        return bereich;
    }

    private H2 erstelleBuchtitel(String buchtitel, String isbn) {
        H2 titel = new H2();
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.3rem").set("line-height", "1.3")
                .set("color", TEXT).set("margin", "0 0 8px").set("overflow-wrap", "anywhere");
        if (isbn == null || isbn.isBlank()) {
            titel.setText(buchtitel);
        } else {
            RouterLink link = new RouterLink(buchtitel, BuchDetailsView.class, isbn);
            link.getStyle().set("color", "inherit").set("text-decoration", "underline")
                    .set("text-decoration-thickness", "1px").set("text-underline-offset", "3px");
            titel.add(link);
        }
        return titel;
    }

    private Component erstelleVerlinktesCover(BookInfo buch) {
        Div cover = erstelleCover(buch.coverUrl(), buch.titel());
        if (buch.isbn() == null || buch.isbn().isBlank()) {
            return cover;
        }
        RouterLink link = new RouterLink();
        link.setRoute(BuchDetailsView.class, buch.isbn());
        link.add(cover);
        link.getStyle().set("display", "block").set("min-width", "0");
        link.getElement().setAttribute("aria-label", "Buchdetails zu " + buch.titel());
        return link;
    }

    private Div erstelleCover(String coverUrl, String buchtitel) {
        if (coverUrl == null || coverUrl.isBlank()) {
            return erstelleCoverPlatzhalter(buchtitel);
        }
        Div container = new Div();
        container.getStyle().set("width", "100%").set("aspect-ratio", "2 / 3")
                .set("overflow", "hidden").set("border-radius", "4px")
                .set("background", FLAECHE);
        Image cover = new Image(coverUrl, "Cover von " + buchtitel);
        cover.setWidthFull();
        cover.getStyle().set("display", "block").set("aspect-ratio", "2 / 3")
                .set("object-fit", "contain");
        cover.getElement().addEventListener("error", event -> {
            container.removeAll();
            container.add(erstelleCoverPlatzhalter(buchtitel));
        });
        container.add(cover);
        return container;
    }

    private Div erstelleCoverPlatzhalter(String buchtitel) {
        Span hinweis = new Span("Kein Cover");
        hinweis.getElement().setAttribute("aria-hidden", "true");
        Div cover = new Div(hinweis);
        cover.getElement().setAttribute("role", "img");
        cover.getElement().setAttribute("aria-label", "Cover-Platzhalter für " + buchtitel);
        cover.getStyle().set("width", "100%").set("aspect-ratio", "2 / 3")
                .set("display", "flex").set("align-items", "center").set("justify-content", "center")
                .set("background", "#F1E3E0").set("color", BURGUNDER)
                .set("border", "1px solid " + RAHMEN).set("border-left", "4px solid " + BURGUNDER)
                .set("border-radius", "3px 6px 6px 3px").set("box-sizing", "border-box")
                .set("padding", "6px").set("text-align", "center").set("font-size", "0.75rem");
        return cover;
    }

    private Div erstelleSterne(int anzahl) {
        Div sterne = new Div();
        sterne.getElement().setAttribute("role", "img");
        sterne.getElement().setAttribute("aria-label", anzahl + " von 5 Sternen");
        sterne.getStyle().set("display", "flex").set("gap", "2px")
                .set("font-size", "clamp(20px, 5vw, 26px)").set("line-height", "1.3");
        for (int position = 1; position <= 5; position++) {
            Span stern = new Span(position <= anzahl ? "★" : "☆");
            stern.getElement().setAttribute("aria-hidden", "true");
            stern.getStyle().set("color", position <= anzahl ? BURGUNDER : SEKUNDAER);
            sterne.add(stern);
        }
        return sterne;
    }

    private Paragraph erstelleKommentar(String inhalt) {
        Paragraph kommentar = new Paragraph(inhalt);
        kommentar.getStyle().set("margin", "0").set("color", TEXT)
                .set("line-height", "1.65").set("max-width", "65ch")
                .set("white-space", "pre-wrap").set("overflow-wrap", "anywhere");
        return kommentar;
    }

    private Div erstelleLikeInhalt(CommentLikeEntry like) {
        Paragraph auszug = erstelleKommentar("„" + like.commentText() + "“");
        auszug.getStyle().set("color", SEKUNDAER).set("border-left", "2px solid " + RAHMEN)
                .set("padding-left", "12px");
        Div bereich = new Div(erstelleBuchtitel(like.book().titel(), like.book().isbn()), auszug);
        bereich.getStyle().set("margin-top", "10px");
        return bereich;
    }
}