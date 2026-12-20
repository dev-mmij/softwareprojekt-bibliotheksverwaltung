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
 * Zeigt eine Aktivität aus dem Freundeskreis oder eine anonyme Ankündigung im Newsfeed an.
 *
 * @author Moritz Rohla
 */

public class FeedEintrag extends Div {

    private static final DateTimeFormatter ZEITFORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy, HH:mm z", Locale.GERMAN)
            .withZone(ZoneId.of("Europe/Berlin"));

    public FeedEintrag(FeedEntryDto eintrag, boolean letzterEintrag) {
        getElement().setAttribute("role", "article");
        addClassName("bewertung-eintrag");
        if (!letzterEintrag) {
            addClassName("bewertung-trennlinie");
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
        titel.addClassName("bewertung-ankuendigung-titel");
        Paragraph inhalt = erstelleKommentar(ankuendigung.text());
        inhalt.addClassName("bewertung-ankuendigung-text");

        addClassName("bewertung-ankuendigung");
        add(erstelleKopfzeile(titel, zeit), inhalt);
    }

    private void zeigeAktivitaet(Actor actor, String aktion, String zeit, Component inhalt) {
        Span nutzername = new Span(actor.name());
        nutzername.addClassName("bewertung-nutzername");
        Div beschreibung = new Div(nutzername, new Span(" " + aktion));
        beschreibung.addClassName("bewertung-aktivitaet-text");

        Div hauptinhalt = new Div(erstelleKopfzeile(beschreibung, zeit), inhalt);
        hauptinhalt.addClassName("bewertung-hauptinhalt");

        addClassName("bewertung-aktivitaet");
        add(erstelleAvatar(actor), hauptinhalt);
    }

    private Avatar erstelleAvatar(Actor actor) {
        // Ohne Profilbild zeigt der Avatar die Initialen des Nutzers.
        Avatar avatar = new Avatar(actor.name());
        byte[] profilbild = actor.profilbild();
        if (profilbild != null && profilbild.length > 0) {
            avatar.setImageHandler(DownloadHandler.fromInputStream(event ->
                    new DownloadResponse(new ByteArrayInputStream(profilbild),
                            "profilbild-" + actor.id(), null, profilbild.length)));
        }
        avatar.addClassName("bewertung-avatar");
        avatar.getElement().setAttribute("aria-hidden", "true");
        return avatar;
    }

    private Div erstelleKopfzeile(Component links, String zeit) {
        Span zeitangabe = new Span(zeit);
        zeitangabe.addClassName("bewertung-zeit");
        Div kopfzeile = new Div(links, zeitangabe);
        kopfzeile.addClassName("bewertung-kopfzeile");
        return kopfzeile;
    }

    private Div erstelleBuchbereich(BookInfo buch, Component details) {
        Div beschreibung = new Div(erstelleBuchtitel(buch), details);
        beschreibung.addClassName("bewertung-buchinfo");
        Div bereich = new Div(erstelleVerlinktesCover(buch), beschreibung);
        bereich.addClassName("bewertung-buchbereich");
        return bereich;
    }

    private H2 erstelleBuchtitel(BookInfo buch) {
        H2 titel = new H2();
        titel.addClassName("bewertung-buchtitel");
        if (!hatIsbn(buch)) {
            titel.setText(buch.titel());
        } else {
            RouterLink link = new RouterLink(buch.titel(), BuchDetailsView.class, buch.isbn());
            link.addClassName("bewertung-buchtitel-link");
            titel.add(link);
        }
        return titel;
    }

    private Component erstelleVerlinktesCover(BookInfo buch) {
        Div cover = erstelleCover(buch.coverUrl(), buch.titel());
        if (!hatIsbn(buch)) {
            return cover;
        }
        RouterLink link = new RouterLink();
        link.setRoute(BuchDetailsView.class, buch.isbn());
        link.add(cover);
        link.addClassName("bewertung-cover-link");
        link.getElement().setAttribute("aria-label", "Buchdetails zu " + buch.titel());
        return link;
    }

    private static boolean hatIsbn(BookInfo buch) {
        return buch.isbn() != null && !buch.isbn().isBlank();
    }

    private Div erstelleCover(String coverUrl, String buchtitel) {
        if (coverUrl == null || coverUrl.isBlank()) {
            return erstelleCoverPlatzhalter(buchtitel);
        }
        Div container = new Div();
        container.addClassName("bewertung-cover");
        Image cover = new Image(coverUrl, "Cover von " + buchtitel);
        cover.addClassName("bewertung-cover-bild");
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
        cover.addClassName("bewertung-cover-platzhalter");
        return cover;
    }

    private Div erstelleSterne(int anzahl) {
        Div sterne = new Div();
        sterne.getElement().setAttribute("role", "img");
        sterne.getElement().setAttribute("aria-label", anzahl + " von 5 Sternen");
        sterne.addClassName("bewertung-sterne");
        for (int position = 1; position <= 5; position++) {
            boolean gefuellt = position <= anzahl;
            Span stern = new Span(gefuellt ? "★" : "☆");
            stern.getElement().setAttribute("aria-hidden", "true");
            stern.addClassName(gefuellt ? "bewertung-stern-voll" : "bewertung-stern-leer");
            sterne.add(stern);
        }
        return sterne;
    }

    private Paragraph erstelleKommentar(String inhalt) {
        Paragraph kommentar = new Paragraph(inhalt);
        kommentar.addClassName("bewertung-kommentar");
        return kommentar;
    }

    private Div erstelleLikeInhalt(CommentLikeEntry like) {
        Paragraph auszug = erstelleKommentar("„" + like.commentText() + "“");
        auszug.addClassName("bewertung-like-auszug");
        Div bereich = new Div(erstelleBuchtitel(like.book()), auszug);
        bereich.addClassName("bewertung-like-inhalt");
        return bereich;
    }
}