package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.BuchService;
import com.vaadin.flow.component.html.Image;
import java.util.List;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

@Route(value = "newsfeed", layout = MainLayout.class)
@PageTitle("Newsfeed | Readly")
@Menu(title = "Newsfeed", order = 190, icon = LineAwesomeIconUrl.NEWSPAPER)
@PermitAll
public class NewsfeedView extends VerticalLayout {

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text, #252525)";
    private final String sekundaer = "var(--readly-text-sekundaer, #626262)";
    private final String flaeche = "var(--readly-flaeche, #FFFFFF)";
    private final String rahmen = "var(--readly-rahmen, #D8D8D8)";

    public NewsfeedView(BuchService buchService) {
        setWidthFull();
        setPadding(true);
        setSpacing(true);
        getStyle().set("max-width", "850px").set("margin", "0 auto")
                .set("box-sizing", "border-box").set("min-width", "0");
        add(erstelleKopfbereich());

        List<Buch> buecher = buchService.searchByTitel("");
        if (buecher.isEmpty()) {
            Paragraph hinweis = new Paragraph("Noch keine Bücher im Katalog vorhanden.");
            hinweis.getStyle().set("color", sekundaer).set("line-height", "1.6");
            add(hinweis);
            return;
        }
        // !!
        // TESTDATEN
        // !!
        Buch erstesBuch = buecher.get(0);
        Buch zweitesBuch;

        if (buecher.size() > 1) {
            zweitesBuch = buecher.get(1);
        } else {
            zweitesBuch = erstesBuch;
        }

        Div feed = new Div();
        feed.setWidthFull();
        feed.getStyle().set("background", flaeche).set("border", "1px solid " + rahmen)
                .set("border-radius", "12px").set("box-sizing", "border-box");
        feed.add(
                erstelleEintrag("Lisa", "hat ein Buch bewertet", "Vor 10 Minuten",
                        erstelleBuchbereich(erstesBuch, erstelleSterne(4)), false),
                erstelleEintrag("Tom", "hat einen Kommentar geschrieben", "Vor 30 Minuten",
                        erstelleBuchbereich(zweitesBuch, erstelleKommentar(
                                "TEST: Die Atmosphäre hat mich direkt in die Geschichte hineingezogen.")), false),
                erstelleEintrag("Mia", "gefällt Lisas Kommentar", "Vor 1 Stunde",
                        erstelleLikeInhalt(erstesBuch.getTitel(),
                                "TEST: Tolles Buch."), true)
        );
        add(feed);
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Newsfeed");
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", text).set("margin", "0");
        Paragraph beschreibung = new Paragraph("Bewertungen, Kommentare und Likes aus deinem Freundeskreis.");
        beschreibung.getStyle().set("color", sekundaer).set("margin", "8px 0 0");
        Paragraph demo = new Paragraph("TEST: Bücher und Cover stammen aus dem Katalog. "
                + "Personen, Bewertungen, Kommentare, Likes und Zeitangaben sind Testdaten.");
        demo.getStyle().set("color", sekundaer).set("font-size", "0.85rem").set("margin", "10px 0 0");
        VerticalLayout kopf = new VerticalLayout(titel, beschreibung, demo);
        kopf.setPadding(false);
        kopf.setSpacing(false);
        kopf.setWidthFull();
        return kopf;
    }

    private Div erstelleEintrag(String name, String aktion,
                                String zeit, Component inhalt, boolean letzterEintrag) {
        Avatar avatar = new Avatar();
        avatar.setWidth("100%");
        avatar.getStyle().set("height", "auto").set("aspect-ratio", "1");
        avatar.getElement().setAttribute("aria-hidden", "true");

        Span nutzername = new Span(name);
        nutzername.getStyle().set("font-weight", "600").set("color", text);
        Div aktivitaet = new Div(nutzername, new Span(" " + aktion));
        aktivitaet.getStyle().set("color", sekundaer).set("line-height", "1.5")
                .set("min-width", "0").set("overflow-wrap", "anywhere");
        Span zeitangabe = new Span(zeit);
        zeitangabe.getStyle().set("color", sekundaer).set("font-size", "0.8rem")
                .set("white-space", "nowrap");
        Div kopf = new Div(aktivitaet, zeitangabe);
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

    private Div erstelleBuchbereich(Buch buch, Component details) {
        H2 titel = erstelleBuchtitel(buch.getTitel());
        Div beschreibung = new Div(titel, details);
        beschreibung.getStyle().set("min-width", "0");
        Div bereich = new Div(erstelleCover(buch), beschreibung);
        bereich.getStyle().set("display", "grid")
                .set("grid-template-columns", "clamp(56px, 14vw, 82px) minmax(0, 1fr)")
                .set("gap", "clamp(12px, 3vw, 20px)").set("align-items", "start")
                .set("margin-top", "14px");
        return bereich;
    }

    private H2 erstelleBuchtitel(String buchtitel) {
        // Buchdetailseite existiert noch nicht, daher noch kein Link
        H2 titel = new H2(buchtitel);
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.3rem").set("line-height", "1.3")
                .set("color", text).set("margin", "0 0 8px").set("overflow-wrap", "anywhere");
        return titel;
    }

    private Div erstelleCover(Buch buch) {
        String coverUrl = buch.getCoverUrl();
        String buchtitel = buch.getTitel();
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

    private Div erstelleLikeInhalt(String buchtitel, String kommentartext) {
        Paragraph auszug = erstelleKommentar("„" + kommentartext + "“");
        auszug.getStyle().set("color", sekundaer).set("border-left", "2px solid " + rahmen)
                .set("padding-left", "12px");
        Div bereich = new Div(erstelleBuchtitel(buchtitel), auszug);
        bereich.getStyle().set("margin-top", "10px");
        return bereich;
    }
}
