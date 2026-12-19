package com.softwareprojekt.gruppe8.bewertung.views;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.service.FeedService;
import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.common.views.ReadlySeitennavigation;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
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
@StyleSheet("styles/bewertung/bewertung.css")
public class NewsfeedView extends VerticalLayout {

    private static final Logger LOG = LoggerFactory.getLogger(NewsfeedView.class);
    private static final int SEITENGROESSE = 20;

    private final FeedService feedService;
    private final Div feed = new Div();
    private final ReadlySeitennavigation navigation = new ReadlySeitennavigation(this::ladeSeite);

    public NewsfeedView(FeedService feedService) {
        this.feedService = feedService;
        addClassName("bewertung-view");

        feed.addClassName("bewertung-feed");
        navigation.addClassName("bewertung-navigation");
        add(new Seitenkopf("Newsfeed",
                        "Neuigkeiten aus deinem Freundeskreis und Ankündigungen von Readly."),
                feed, navigation);
        ladeSeite(0);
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

            if (ergebnis.getTotalPages() == 0) {
                navigation.zeigeHinweis("Keine Einträge");
            } else {
                navigation.aktualisiere(ergebnis.getNumber(), ergebnis.getTotalPages());
            }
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
        hinweis.addClassName("bewertung-hinweis");
        feed.add(hinweis);
    }

    private void zeigeLadefehler(String nachricht) {
        feed.removeAll();
        zeigeHinweis(nachricht);
        navigation.zeigeHinweis("Laden fehlgeschlagen");
    }
}