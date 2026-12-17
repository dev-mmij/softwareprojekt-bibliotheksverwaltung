//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.common.views.ReadlySeitennavigation;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService.ArchivBuch;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.select.Select;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.RouterLink;

import java.time.format.DateTimeFormatter;
import java.util.Objects;

// Zeigt abgeschlossene Bücher seitenweise und verlinkt auf die eigenen Tagebucheinträge.
@StyleSheet("context://styles/tagebuch/tagebuch-common.css")
@StyleSheet("context://styles/tagebuch/lesekalender.css")
@StyleSheet("context://styles/tagebuch/buecherarchiv.css")
final class BuecherarchivView extends VerticalLayout {

    private final TagebuchService tagebuchService;
    private final AuthenticatedUser authenticatedUser;
    private final Div raster = new Div();
    private final Span anzahl = new Span();
    private final ReadlySeitennavigation navigation = new ReadlySeitennavigation(this::ladeSeite);
    private final TextField suche = new TextField();
    private final Select<String> sortierung = new Select<>();
    private int seite;
    private Long angezeigterBenutzerId;

    // Initialisiert das Archiv mit der ersten Seite.
    BuecherarchivView(TagebuchService tagebuchService, AuthenticatedUser authenticatedUser) {
        this.tagebuchService = tagebuchService;
        this.authenticatedUser = authenticatedUser;
        setWidthFull();
        setPadding(false);
        addClassName("buecherarchiv-view");
        H2 titel = new H2("Bücherarchiv");
        titel.addClassName("buecherarchiv-titel");
        Paragraph beschreibung = new Paragraph("Deine gelesenen Bücher und persönlichen Notizen auf einen Blick.");
        beschreibung.addClassName("buecherarchiv-beschreibung");
        anzahl.addClassName("buecherarchiv-anzahl");
        raster.setWidthFull();
        raster.addClassName("buecherarchiv-raster");
        suche.setPlaceholder("Buch oder Autor suchen …");
        suche.setMaxLength(200);
        suche.setClearButtonVisible(true);
        suche.setValueChangeMode(ValueChangeMode.LAZY);
        suche.getElement().setAttribute("aria-label", "Buch oder Autor suchen");
        sortierung.setItems("Zuletzt gelesen", "Älteste zuerst", "Titel A–Z");
        sortierung.setValue("Zuletzt gelesen");
        sortierung.getElement().setAttribute("aria-label", "Sortierung");
        HorizontalLayout filter = new HorizontalLayout(suche, sortierung);
        filter.setWidthFull();
        filter.addClassName("buecherarchiv-filter");
        suche.addClassName("buecherarchiv-suche");
        suche.addValueChangeListener(event -> ladeSeite(0));
        sortierung.addValueChangeListener(event -> ladeSeite(0));
        add(titel, beschreibung, filter, anzahl, raster, navigation);
        ladeSeite(0);
    }

    // Lädt eine Archivseite, prüft den Benutzer erneut und aktualisiert die Navigation.
    private void ladeSeite(int zielseite) {
        raster.removeAll();
        anzahl.setText("");
        navigation.aktualisiere(0, 0);
        User benutzer = authenticatedUser.get().orElse(null);
        if (benutzer == null || benutzer.getId() == null) {
            angezeigterBenutzerId = null;
            raster.add(new Paragraph("Bitte melde dich an."));
            return;
        }
        if (!Objects.equals(angezeigterBenutzerId, benutzer.getId())) {
            zielseite = 0;
            angezeigterBenutzerId = benutzer.getId();
        }
        try {
            String sort = switch (sortierung.getValue()) {
                case "Älteste zuerst" -> "alt";
                case "Titel A–Z" -> "titel";
                default -> "neu";
            };
            var archiv = tagebuchService.ladeArchivseite(benutzer.getId(), zielseite, suche.getValue(), sort);
            seite = archiv.seite();
            anzahl.setText(archiv.gesamt() + (archiv.gesamt() == 1 ? " gelesenes Buch" : " gelesene Bücher"));
            if (archiv.buecher().isEmpty()) {
                raster.add(new Paragraph(suche.getValue().isBlank() ? "Du hast noch keine Bücher als gelesen markiert." : "Keine passenden Bücher gefunden."));
                return;
            }
            archiv.buecher().forEach(buch -> raster.add(erstelleBuchkarte(buch)));
            navigation.aktualisiere(seite, archiv.seitenanzahl());
        } catch (RuntimeException exception) {
            raster.removeAll();
            raster.add(new Paragraph("Das Bücherarchiv konnte nicht geladen werden."));
        }
    }

    // Erstellt eine einheitliche Archivkarte mit Cover und Abschlussdatum.
    private Div erstelleBuchkarte(ArchivBuch buch) {
        Div karte = ReadlyUi.erstelleKarte("kalender-karte", false);
        karte.addClassName("buecherarchiv-karte");
        RouterLink cover = LesekalenderView.erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), "kalender-buchlink-archiv");
        H3 titel = new H3(buch.titel());
        titel.addClassName("buecherarchiv-buchtitel");
        Span status = new Span("✓ Gelesen");
        status.addClassName("buecherarchiv-status");
        Span seiten = new Span(buch.seitenzahl() != null && buch.seitenzahl() > 0 ? buch.seitenzahl() + " Seiten" : "Seitenzahl unbekannt");
        Span datum = new Span(buch.beendetAm() == null ? "Abschlussdatum unbekannt"
                : "Gelesen am " + buch.beendetAm().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        datum.addClassName("buecherarchiv-datum");
        RouterLink details = new RouterLink("Einträge ansehen ›", TagebuchBuchDetailView.class, buch.buchId());
        details.addClassName("buecherarchiv-details");
        karte.add(cover, titel, status);
        if (!buch.autoren().isBlank()) karte.add(new Span(buch.autoren()));
        karte.add(seiten);
        if (buch.begonnenAm() != null) {
            Span beginn = new Span("Begonnen am " + buch.begonnenAm().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            beginn.addClassName("buecherarchiv-beginn");
            karte.add(beginn);
        }
        karte.add(datum);
        String lesezeit = buch.begonnenAm() != null && buch.beendetAm() != null && !buch.beendetAm().isBefore(buch.begonnenAm())
                ? " · " + (java.time.temporal.ChronoUnit.DAYS.between(buch.begonnenAm(), buch.beendetAm()) + 1) + " Tage" : "";
        Span historie = new Span(buch.eintraege() + " Einträge · " + buch.notizen() + " Notizen" + lesezeit);
        historie.addClassName("buecherarchiv-historie");
        karte.add(historie, details);
        return karte;
    }
}
