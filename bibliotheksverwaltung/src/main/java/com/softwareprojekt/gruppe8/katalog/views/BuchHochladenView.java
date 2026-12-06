package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.katalog.service.BuchUploadValidator;
import com.softwareprojekt.gruppe8.katalog.views.components.BuchAngabenCard;
import com.softwareprojekt.gruppe8.katalog.views.components.BuchCoverCard;
import com.softwareprojekt.gruppe8.katalog.views.components.BuchHochladenCard;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;

import java.util.List;
import java.util.Set;

@Route(value = "buch-hochladen", layout = MainLayout.class)
@PageTitle("Buch erstellen / hochladen | Readly")
@StyleSheet("styles/katalog/buch-erstellen.css")
@PermitAll
public class BuchHochladenView extends Div {

    private final BuchRepository buchRepository;
    private final AutorRepository autorRepository;
    private final GenreRepository genreRepository;
    private final BuchUploadValidator validator = new BuchUploadValidator();

    private final BuchAngabenCard angabenCard;
    private final BuchCoverCard coverCard;
    private final BuchHochladenCard buchHochladenCard;
    private final Checkbox rechteCheckbox = new Checkbox(
            "Ich bin zur Veröffentlichung berechtigt und besitze die nötigen Rechte an Text und Cover."
    );
    private final Span footerHint = new Span();
    private final Button publishButton = new Button("Buch veröffentlichen");

    public BuchHochladenView(BuchRepository buchRepository,
                             AutorRepository autorRepository,
                             GenreRepository genreRepository) {
        this.buchRepository = buchRepository;
        this.autorRepository = autorRepository;
        this.genreRepository = genreRepository;

        addClassName("buch-hochladen-view");

        List<String> autorenNamen = autorRepository.findAll().stream().map(Autor::getName).sorted().toList();
        List<String> genreNamen = genreRepository.findAll().stream().map(Genre::getBezeichnung).sorted().toList();

        this.angabenCard = new BuchAngabenCard(autorenNamen, genreNamen, this::updateFormState);
        this.coverCard = new BuchCoverCard();
        this.buchHochladenCard = new BuchHochladenCard(this::updateFormState);

        Div container = new Div(
                createHeader(),
                createMainGrid(),
                createFooter()
        );
        container.addClassName("buch-hochladen-container");

        add(container);
        updateFormState();
    }

    private Div createHeader() {
        H1 title = new H1("Buch erstellen / hochladen");
        title.addClassName("buch-hochladen-title");

        Paragraph subtitle = new Paragraph("Bringe deine nächste Geschichte in die Readly-Bibliothek.");
        subtitle.addClassName("buch-hochladen-subtitle");

        Div titleGroup = new Div(title, subtitle);

        Span badge = new Span("Neu · Noch nicht veröffentlicht");
        badge.addClassName("buch-hochladen-status-badge");

        Div header = new Div(titleGroup, badge);
        header.addClassName("buch-hochladen-header");
        return header;
    }

    private Div createMainGrid() {
        Div rightsCard = new Div();
        rightsCard.addClassName("readly-upload-card");
        rechteCheckbox.addValueChangeListener(e -> updateFormState());

        Paragraph rightsHint = new Paragraph(
                "Nach dem Veröffentlichen erscheint dein Buch im Katalog und auf deiner Autorenseite."
        );
        rightsHint.addClassName("rights-checkbox-hint");
        rightsCard.add(rechteCheckbox, rightsHint);

        Div leftCol = new Div(angabenCard, rightsCard);
        leftCol.addClassName("buch-hochladen-left-col");

        Div rightCol = new Div(coverCard, buchHochladenCard);
        rightCol.addClassName("buch-hochladen-right-col");

        Div grid = new Div(leftCol, rightCol);
        grid.addClassName("buch-hochladen-grid");
        return grid;
    }

    private Div createFooter() {
        footerHint.addClassName("footer-validation-hint");

        publishButton.addClassName("publish-button");
        publishButton.setEnabled(false);
        publishButton.addClickListener(e -> handlePublish());

        Div footer = new Div(footerHint, publishButton);
        footer.addClassName("buch-hochladen-footer");
        return footer;
    }

    private void updateFormState() {
        coverCard.updateCover(
                angabenCard.getTitel(),
                angabenCard.getAutor(),
                angabenCard.getGenre(),
                angabenCard.getIsbn()
        );

        BuchUploadValidator.ValidationResult result = validator.validate(
                angabenCard,
                buchHochladenCard,
                Boolean.TRUE.equals(rechteCheckbox.getValue())
        );

        footerHint.setText(result.statusMessage());
        publishButton.setEnabled(result.valid());
    }

    private void handlePublish() {
        String titel = angabenCard.getTitel().trim();
        String autorName = angabenCard.getAutor().trim();
        String genreName = angabenCard.getGenre();

        Buch neuesBuch = new Buch();
        neuesBuch.setTitel(titel);
        neuesBuch.setBeschreibung(angabenCard.getKlappentext().trim());
        neuesBuch.setSprache(angabenCard.getSprache());
        if (angabenCard.getSeiten() != null) {
            neuesBuch.setSeitenzahl(angabenCard.getSeiten());
        }
        if (coverCard.getValidIsbn() != null) {
            neuesBuch.setIsbn(coverCard.getValidIsbn());
        }

        Autor autor = autorRepository.findAll().stream()
                .filter(a -> a.getName() != null && a.getName().equalsIgnoreCase(autorName))
                .findFirst()
                .orElseGet(() -> {
                    Autor neu = new Autor();
                    neu.setName(autorName);
                    return autorRepository.save(neu);
                });
        neuesBuch.setAutoren(Set.of(autor));

        genreRepository.findAll().stream()
                .filter(g -> g.getBezeichnung() != null && g.getBezeichnung().equalsIgnoreCase(genreName))
                .findFirst()
                .ifPresent(genre -> neuesBuch.setGenres(Set.of(genre)));

        Buch gespeichert = buchRepository.save(neuesBuch);

        Notification.show("„" + gespeichert.getTitel() + "“ wurde erfolgreich veröffentlicht!",
                        4000, Notification.Position.TOP_CENTER)
                .addThemeVariants(NotificationVariant.LUMO_SUCCESS);

        UI.getCurrent().navigate(BuchDetailsView.class, String.valueOf(gespeichert.getIsbn()));
    }
}