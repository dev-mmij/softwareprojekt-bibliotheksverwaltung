package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.service.FeedService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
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
import java.util.List;

import static com.softwareprojekt.gruppe8.bewertung.views.FeedEintrag.FLAECHE;
import static com.softwareprojekt.gruppe8.bewertung.views.FeedEintrag.RAHMEN;
import static com.softwareprojekt.gruppe8.bewertung.views.FeedEintrag.SEKUNDAER;

/**
 * Zeigt den Newsfeed des angemeldeten Nutzers: Bewertungen, Kommentare und Likes der
 * Freunde sowie Ankündigungen von Readly, seitenweise. Die Darstellung eines einzelnen
 * Eintrags übernimmt {@link FeedEintrag}.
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
                .set("background", FLAECHE).set("border", "1px solid " + RAHMEN)
                .set("border-radius", "12px").set("box-sizing", "border-box");
        add(new Seitenkopf("Newsfeed",
                        "Neuigkeiten aus deinem Freundeskreis und Ankündigungen von Readly."),
                feed, erstelleSeitennavigation());
        ladeSeite(0);
    }

    private Div erstelleSeitennavigation() {
        zurueck.addClickListener(event -> ladeSeite(Math.max(0, aktuelleSeite - 1)));
        weiter.addClickListener(event -> ladeSeite(aktuelleSeite + 1));
        seitenInfo.getStyle().set("color", SEKUNDAER).set("font-size", "0.85rem");
        seitenInfo.getElement().setAttribute("aria-live", "polite");
        Div navigation = new Div(zurueck, seitenInfo, weiter);
        navigation.setWidthFull();
        navigation.getStyle().set("max-width", "850px").set("margin", "0 auto")
                .set("display", "flex").set("align-items", "center")
                .set("justify-content", "center").set("flex-wrap", "wrap").set("gap", "12px");
        return navigation;
    }

    private void ladeSeite(int seite) {
        try {
            Page<FeedEntryDto> ergebnis = feedService.getFeed(seite, SEITENGROESSE);
            // Falls durch Löschungen die angeforderte Seite nicht mehr existiert.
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
                    feed.add(new FeedEintrag(eintraege.get(i), i == eintraege.size() - 1));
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
            zeigeLadefehler("Der Newsfeed konnte nicht geladen werden. Bitte lade "
                    + "die Seite neu und versuche es erneut.");
        }
    }

    private void zeigeHinweis(String nachricht) {
        Paragraph hinweis = new Paragraph(nachricht);
        hinweis.getStyle().set("padding", "20px").set("margin", "0")
                .set("color", SEKUNDAER).set("line-height", "1.6");
        feed.add(hinweis);
    }

    private void zeigeLadefehler(String nachricht) {
        feed.removeAll();
        zeigeHinweis(nachricht);
        zurueck.setEnabled(false);
        weiter.setEnabled(false);
        seitenInfo.setText("Laden fehlgeschlagen");
    }
}