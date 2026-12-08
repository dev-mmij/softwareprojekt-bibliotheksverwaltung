//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService;
import com.softwareprojekt.gruppe8.tagebuch.service.TagebuchService.ArchivBuch;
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
        getStyle().set("min-width", "0");
        H2 titel = new H2("Bücherarchiv");
        titel.getStyle().set("font-family", "var(--readly-schrift-ueberschrift)").set("margin-bottom", "0");
        Paragraph beschreibung = new Paragraph("Deine gelesenen Bücher und persönlichen Notizen auf einen Blick.");
        beschreibung.getStyle().set("color", "var(--readly-text-sekundaer)").set("margin", "0");
        anzahl.getStyle().set("font-weight", "600").set("color", "var(--readly-primaer)");
        raster.setWidthFull();
        raster.getStyle().set("display", "grid").set("grid-template-columns", "repeat(auto-fit, minmax(220px, 1fr))")
                .set("gap", "14px");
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
        filter.getStyle().set("flex-wrap", "wrap");
        suche.getStyle().set("flex", "1 1 200px");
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
        Div karte = LesekalenderView.erstelleKarte();
        karte.getStyle().set("display", "flex").set("flex-direction", "column").set("align-items", "center")
                .set("gap", "8px").set("text-align", "center");
        RouterLink cover = LesekalenderView.erstelleBuchlink(buch.buchId(), buch.titel(), buch.coverUrl(), "96px");
        H3 titel = new H3(buch.titel());
        titel.getStyle().set("margin", "0").set("font-size", "1.1rem").set("font-family", "var(--readly-schrift-ueberschrift)");
        Span status = new Span("✓ Gelesen");
        status.getStyle().set("color", "var(--lumo-success-text-color)").set("font-size", "0.85rem");
        Span seiten = new Span(buch.seitenzahl() != null && buch.seitenzahl() > 0 ? buch.seitenzahl() + " Seiten" : "Seitenzahl unbekannt");
        Span datum = new Span(buch.beendetAm() == null ? "Abschlussdatum unbekannt"
                : "Gelesen am " + buch.beendetAm().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
        datum.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.85rem");
        RouterLink details = new RouterLink("Einträge ansehen ›", TagebuchBuchDetailView.class, buch.buchId());
        details.getStyle().set("color", "var(--readly-primaer)").set("font-weight", "600").set("margin-top", "auto");
        karte.add(cover, titel, status);
        if (!buch.autoren().isBlank()) karte.add(new Span(buch.autoren()));
        karte.add(seiten);
        if (buch.begonnenAm() != null) {
            Span beginn = new Span("Begonnen am " + buch.begonnenAm().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            beginn.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.85rem");
            karte.add(beginn);
        }
        karte.add(datum);
        String lesezeit = buch.begonnenAm() != null && buch.beendetAm() != null && !buch.beendetAm().isBefore(buch.begonnenAm())
                ? " · " + (java.time.temporal.ChronoUnit.DAYS.between(buch.begonnenAm(), buch.beendetAm()) + 1) + " Tage" : "";
        Span historie = new Span(buch.eintraege() + " Einträge · " + buch.notizen() + " Notizen" + lesezeit);
        historie.getStyle().set("color", "var(--readly-text-sekundaer)").set("font-size", "0.85rem");
        karte.add(historie, details);
        return karte;
    }
}
