package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.service.FeedService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.views.BuchDetailsView;
import com.vaadin.flow.router.RouterLink;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.security.access.AccessDeniedException;
import org.vaadin.lineawesome.LineAwesomeIconUrl;
import java.io.ByteArrayInputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Zeigt den Newsfeed des angemeldeten Nutzers: Bewertungen, Kommentare und Likes der
 * Freunde sowie Ankündigungen von Readly, seitenweise, mit Profilbildern und Links zu
 * den Buchdetails.
 *
 * @author Moritz Rohla
 */

@Route(value = "newsfeed", layout = MainLayout.class)
@PageTitle("Newsfeed | Readly")
@Menu(title = "Newsfeed", order = 190, icon = LineAwesomeIconUrl.NEWSPAPER)
@PermitAll
@StyleSheet("styles/empfehlung/empfehlung.css")
public class NewsfeedView extends VerticalLayout {

    private static final Logger LOG = LoggerFactory.getLogger(NewsfeedView.class);
    private static final int SEITENGROESSE = 20;
    private static final DateTimeFormatter ZEITFORMAT = DateTimeFormatter
            .ofPattern("dd.MM.yyyy, HH:mm z", Locale.GERMAN)
            .withZone(ZoneId.of("Europe/Berlin"));

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text, #252525)";
    private final String sekundaer = "var(--readly-text-sekundaer, #626262)";
    private final String flaeche = "var(--readly-flaeche, #FFFFFF)";
    private final String rahmen = "var(--readly-rahmen, #D8D8D8)";

    private final FeedService feedService;
    private final Div feed = new Div();
    private final Button zurueck = new Button("Zurück");
    private final Button weiter = new Button("Weiter");
    private final Span seitenInfo = new Span();
    private int aktuelleSeite = 0;

    public NewsfeedView(FeedService feedService) {
        this.feedService = feedService;
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        setAlignItems(Alignment.START);
        addClassName("empfehlung-view");
        getStyle().set("box-sizing", "border-box").set("min-width", "0")
                .set("max-width", "none").set("margin", "0");

        feed.setWidthFull();
        feed.getStyle().set("max-width", "850px").set("margin", "0 auto")
                .set("background", flaeche).set("border", "1px solid " + rahmen)
                .set("border-radius", "12px").set("box-sizing", "border-box");
        add(erstelleKopfbereich(), feed, erstelleSeitennavigation());
        ladeSeite(0);
    }

    private Component erstelleKopfbereich() {
        H2 titel = new H2("Newsfeed");
        titel.addClassName("seiten-titel");
        titel.getStyle().set("text-align", "left").set("align-self", "flex-start");
        Paragraph beschreibung = new Paragraph("Neuigkeiten aus deinem Freundeskreis und Ankündigungen von Readly.");
        beschreibung.addClassName("seiten-beschreibung");
        beschreibung.getStyle().set("text-align", "left").set("align-self", "flex-start");
        VerticalLayout kopf = new VerticalLayout(titel, beschreibung);
        kopf.setPadding(false);
        kopf.setSpacing(false);
        kopf.setWidthFull();
        kopf.setAlignItems(Alignment.START);
        kopf.getStyle().set("text-align", "left").set("margin", "0")
                .set("max-width", "none").set("align-self", "flex-start");
        return kopf;
    }

    private Component erstelleSeitennavigation() {
        zurueck.addClickListener(event -> ladeSeite(Math.max(0, aktuelleSeite - 1)));
        weiter.addClickListener(event -> ladeSeite(aktuelleSeite + 1));
        Button aktualisieren = new Button("Aktualisieren", event -> ladeSeite(0));
        seitenInfo.getStyle().set("color", sekundaer).set("font-size", "0.85rem");
        seitenInfo.getElement().setAttribute("aria-live", "polite");
        Div navigation = new Div(zurueck, seitenInfo, weiter, aktualisieren);
        navigation.setWidthFull();
        navigation.getStyle().set("max-width", "850px").set("margin", "0 auto")
                .set("display", "flex").set("align-items", "center")
                .set("justify-content", "center").set("flex-wrap", "wrap").set("gap", "12px");
        return navigation;
    }

    private void ladeSeite(int seite) {
        try {
            Page<FeedEntryDto> ergebnis = feedService.getFeed(seite, SEITENGROESSE);
            if (ergebnis.getTotalPages() > 0 && seite >= ergebnis.getTotalPages()) {
                ergebnis = feedService.getFeed(ergebnis.getTotalPages() - 1, SEITENGROESSE);
            }

            feed.removeAll();
            List<FeedEntryDto> eintraege = ergebnis.getContent();
            if (eintraege.isEmpty()) {
                zeigeHinweis("Noch keine Einträge auf dieser Seite. Hier erscheinen Aktivitäten "
                        + "deiner bestätigten Freunde und Ankündigungen von Readly.");
            } else {
                for (int i = 0; i < eintraege.size(); i++) {
                    feed.add(erstelleAktivitaet(eintraege.get(i), i == eintraege.size() - 1));
                }
            }

            aktuelleSeite = ergebnis.getTotalElements() == 0 ? 0 : ergebnis.getNumber();
            zurueck.setEnabled(aktuelleSeite > 0);
            weiter.setEnabled(ergebnis.hasNext());
            seitenInfo.setText(ergebnis.getTotalPages() == 0 ? "Keine Einträge"
                    : "Seite " + (aktuelleSeite + 1) + " von " + ergebnis.getTotalPages());
        } catch (AccessDeniedException exception) {
            zeigeLadefehler("Bitte melde dich erneut an, um deinen Newsfeed zu sehen.");
        } catch (RuntimeException exception) {
            LOG.error("Newsfeed konnte nicht geladen werden", exception);
            zeigeLadefehler("Der Newsfeed konnte nicht geladen werden. Bitte versuche es "
                    + "über Aktualisieren erneut.");
        }
    }

    private void zeigeHinweis(String nachricht) {
        Paragraph hinweis = new Paragraph(nachricht);
        hinweis.getStyle().set("padding", "20px").set("margin", "0")
                .set("color", sekundaer).set("line-height", "1.6");
        feed.add(hinweis);
    }

    private void zeigeLadefehler(String nachricht) {
        feed.removeAll();
        zeigeHinweis(nachricht);
        zurueck.setEnabled(false);
        weiter.setEnabled(false);
        seitenInfo.setText("Laden fehlgeschlagen");
    }
    private Component erstelleAktivitaet(FeedEntryDto eintrag, boolean letzterEintrag) {
        String zeit = ZEITFORMAT.format(eintrag.createdAt());
        return switch (eintrag.type()) {
            case RATING -> erstelleEintrag(eintrag, "hat ein Buch bewertet", zeit,
                    erstelleBuchbereich(eintrag, erstelleSterne(eintrag.stars())), letzterEintrag);
            case COMMENT -> erstelleEintrag(eintrag, "hat einen Kommentar geschrieben", zeit,
                    erstelleBuchbereich(eintrag, erstelleKommentar(eintrag.commentText())), letzterEintrag);
            case COMMENT_LIKE -> erstelleEintrag(eintrag,
                    "gefällt der Kommentar von " + eintrag.commentAuthorName(), zeit,
                    erstelleLikeInhalt(eintrag), letzterEintrag);
            case ANNOUNCEMENT -> erstelleAnkuendigungseintrag(eintrag, zeit, letzterEintrag);
        };
    }

    private Div erstelleAnkuendigungseintrag(FeedEntryDto eintrag, String zeit, boolean letzterEintrag) {
        Span titel = new Span(eintrag.announcementTitle());
        titel.getStyle().set("font-weight", "600").set("color", text)
                .set("line-height", "1.5").set("min-width", "0").set("overflow-wrap", "anywhere");
        Span zeitangabe = new Span(zeit);
        zeitangabe.getStyle().set("color", sekundaer).set("font-size", "0.8rem")
                .set("white-space", "nowrap");
        Div kopf = new Div(titel, zeitangabe);
        kopf.getStyle().set("display", "flex").set("justify-content", "space-between")
                .set("align-items", "baseline").set("flex-wrap", "wrap").set("gap", "4px 16px");

        Paragraph inhalt = erstelleKommentar(eintrag.announcementText());
        inhalt.getStyle().set("margin-top", "10px");

        Div ankuendigung = new Div(kopf, inhalt);
        ankuendigung.getElement().setAttribute("role", "article");
        ankuendigung.getStyle().set("min-width", "0")
                .set("padding", "clamp(16px, 3vw, 24px)").set("box-sizing", "border-box");
        if (!letzterEintrag) {
            ankuendigung.getStyle().set("border-bottom", "1px solid " + rahmen);
        }
        return ankuendigung;
    }

    private Div erstelleEintrag(FeedEntryDto aktivitaet, String aktion,
                                String zeit, Component inhalt, boolean letzterEintrag) {
        String name = aktivitaet.actorName();
        Avatar avatar = new Avatar(name);
        byte[] profilbild = aktivitaet.actorProfilbild();
        if (profilbild != null && profilbild.length > 0) {
            avatar.setImageHandler(DownloadHandler.fromInputStream(event ->
                    new DownloadResponse(new ByteArrayInputStream(profilbild),
                            "profilbild-" + aktivitaet.actorId(), null, profilbild.length)));
        }
        avatar.setWidth("100%");
        avatar.getStyle().set("height", "auto").set("aspect-ratio", "1");
        avatar.getElement().setAttribute("aria-hidden", "true");

        Span nutzername = new Span(name);
        nutzername.getStyle().set("font-weight", "600").set("color", text);
        Div beschreibung = new Div(nutzername, new Span(" " + aktion));
        beschreibung.getStyle().set("color", sekundaer).set("line-height", "1.5")
                .set("min-width", "0").set("overflow-wrap", "anywhere");
        Span zeitangabe = new Span(zeit);
        zeitangabe.getStyle().set("color", sekundaer).set("font-size", "0.8rem")
                .set("white-space", "nowrap");
        Div kopf = new Div(beschreibung, zeitangabe);
        kopf.getStyle().set("display", "flex").set("justify-content", "space-between")
                .set("align-items", "baseline").set("flex-wrap", "wrap").set("gap", "4px 16px");

        Div hauptinhalt = new Div(kopf, inhalt);
        hauptinhalt.getStyle().set("min-width", "0");
        Div eintrag = new Div(avatar, hauptinhalt);
        eintrag.getElement().setAttribute("role", "article");
        eintrag.getStyle().set("display", "grid")
                .set("grid-template-columns", "clamp(32px, 7vw, 44px) minmax(0, 1fr)")
                .set("gap", "clamp(10px, 2vw, 18px)").set("align-items", "start")
                .set("padding", "clamp(16px, 3vw, 24px)").set("box-sizing", "border-box");
        if (!letzterEintrag) {
            eintrag.getStyle().set("border-bottom", "1px solid " + rahmen);
        }
        return eintrag;
    }
    private Div erstelleBuchbereich(FeedEntryDto eintrag, Component details) {
        H2 titel = erstelleBuchtitel(eintrag.buchTitel(), eintrag.isbn());
        Div beschreibung = new Div(titel, details);
        beschreibung.getStyle().set("min-width", "0");
        Div bereich = new Div(erstelleVerlinktesCover(eintrag), beschreibung);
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
                .set("color", text).set("margin", "0 0 8px").set("overflow-wrap", "anywhere");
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

    private Component erstelleVerlinktesCover(FeedEntryDto eintrag) {
        Div cover = erstelleCover(eintrag.coverUrl(), eintrag.buchTitel());
        if (eintrag.isbn() == null || eintrag.isbn().isBlank()) {
            return cover;
        }
        RouterLink link = new RouterLink();
        link.setRoute(BuchDetailsView.class, eintrag.isbn());
        link.add(cover);
        link.getStyle().set("display", "block").set("min-width", "0");
        link.getElement().setAttribute("aria-label", "Buchdetails zu " + eintrag.buchTitel());
        return link;
    }

    private Div erstelleCover(String coverUrl, String buchtitel) {
        if (coverUrl == null || coverUrl.isBlank()) {
            return erstelleCoverPlatzhalter(buchtitel);
        }
        Div container = new Div();
        container.getStyle().set("width", "100%").set("aspect-ratio", "2 / 3")
                .set("overflow", "hidden").set("border-radius", "4px")
                .set("background", flaeche);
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
                .set("background", "#F1E3E0").set("color", burgunder)
                .set("border", "1px solid " + rahmen).set("border-left", "4px solid " + burgunder)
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
            stern.getStyle().set("color", position <= anzahl ? burgunder : sekundaer);
            sterne.add(stern);
        }
        return sterne;
    }

    private Paragraph erstelleKommentar(String inhalt) {
        Paragraph kommentar = new Paragraph(inhalt);
        kommentar.getStyle().set("margin", "0").set("color", text)
                .set("line-height", "1.65").set("max-width", "65ch")
                .set("white-space", "pre-wrap").set("overflow-wrap", "anywhere");
        return kommentar;
    }

    private Div erstelleLikeInhalt(FeedEntryDto eintrag) {
        Paragraph auszug = erstelleKommentar("„" + eintrag.commentText() + "“");
        auszug.getStyle().set("color", sekundaer).set("border-left", "2px solid " + rahmen)
                .set("padding-left", "12px");
        Div bereich = new Div(erstelleBuchtitel(eintrag.buchTitel(), eintrag.isbn()), auszug);
        bereich.getStyle().set("margin-top", "10px");
        return bereich;
    }
}