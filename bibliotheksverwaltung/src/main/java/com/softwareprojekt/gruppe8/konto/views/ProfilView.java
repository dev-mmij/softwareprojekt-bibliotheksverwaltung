package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

@Route(value = "mein-konto", layout = MainLayout.class)
@Menu(title = "Mein Profil", order = 500, icon = LineAwesomeIconUrl.USER_SOLID)
@PermitAll
public class ProfilView extends VerticalLayout implements BeforeLeaveObserver {

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text)";
    private final String sekundaer = "var(--readly-text-sekundaer)";
    private final String flaeche = "var(--readly-flaeche)";
    private final String rahmen = "var(--readly-rahmen)";

    private final UserService userService;

    private User aktuellerUser;
    private Profil aktuellesProfil;

    private TextField vorname;
    private TextField nachname;
    private TextField anzeigename;
    private TextField standort;
    private TextArea bio;

    private Span kuerzel;
    private H3 profilAnzeigename;
    private Span profilVollstaendigerName;
    private Span profilStandort;
    private TextField profilId;

    public ProfilView(UserService userService) {
        this.userService = userService;

        setWidthFull();
        setPadding(true);
        setSpacing(true);

        getStyle()
                .set("max-width", "1200px")
                .set("margin", "0 auto")
                .set("box-sizing", "border-box")
                .set("background", "#F7F0E7");

        add(erstelleKopfbereich(), erstelleProfilbereich());
        ladeProfilFuerAngemeldetenBenutzer();
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Mein Profil");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", text)
                .set("margin", "0");

        Paragraph beschreibung = new Paragraph(
                "Ein paar Zeilen über dich und deine Liebe zu Büchern."
        );
        beschreibung.getStyle()
                .set("color", sekundaer)
                .set("margin", "0");

        VerticalLayout bereich = new VerticalLayout(titel, beschreibung);
        bereich.setPadding(false);
        bereich.setSpacing(false);

        return bereich;
    }

    private Component erstelleProfilbereich() {
        HorizontalLayout bereich = new HorizontalLayout(
                erstellePersoenlicheAngaben(),
                erstelleProfilkarte()
        );

        bereich.setWidthFull();
        bereich.setAlignItems(Alignment.START);
        bereich.setSpacing(true);

        return bereich;
    }

    private VerticalLayout erstellePersoenlicheAngaben() {
        H2 titel = new H2("Persönliche Angaben");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.15rem")
                .set("margin", "0")
                .set("color", text);

        vorname = erstelleTextfeld("Vorname");
        nachname = erstelleTextfeld("Nachname");

        HorizontalLayout namen = new HorizontalLayout(vorname, nachname);
        namen.setWidthFull();
        namen.setSpacing(true);
        namen.setFlexGrow(1, vorname);
        namen.setFlexGrow(1, nachname);

        anzeigename = erstelleTextfeld("Anzeigename");
        standort = erstelleTextfeld("Standort");

        bio = new TextArea("Kurze Bio");
        bio.setWidthFull();
        bio.setMinHeight("90px");
        styleTextField(bio);

        Button speichern = new Button("Änderungen speichern");
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichern.getStyle()
                .set("background", burgunder)
                .set("color", "white");
        speichern.addClickListener(event -> speichereProfil());

        HorizontalLayout aktionen = new HorizontalLayout(speichern);
        aktionen.setWidthFull();
        aktionen.setJustifyContentMode(JustifyContentMode.END);
        aktionen.getStyle()
                .set("border-top", "1px solid " + rahmen)
                .set("padding-top", "16px");

        VerticalLayout karte = new VerticalLayout(
                titel, namen, anzeigename, standort, bio, aktionen
        );

        karte.setPadding(true);
        karte.setSpacing(true);
        karte.setWidthFull();
        karte.setMaxWidth("680px");
        styleKarte(karte);

        return karte;
    }

    private VerticalLayout erstelleProfilkarte() {
        kuerzel = new Span();
        kuerzel.getStyle()
                .set("display", "flex")
                .set("align-items", "center")
                .set("justify-content", "center")
                .set("width", "42px")
                .set("height", "42px")
                .set("border-radius", "50%")
                .set("background", "#F1E3E0")
                .set("color", burgunder)
                .set("font-weight", "600");

        profilAnzeigename = new H3();
        profilAnzeigename.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.15rem")
                .set("margin", "12px 0 0")
                .set("color", text);

        profilVollstaendigerName = new Span();
        profilVollstaendigerName.getStyle()
                .set("color", sekundaer)
                .set("font-size", "0.85rem");

        profilStandort = new Span();

        HorizontalLayout ort = new HorizontalLayout(
                new Icon(VaadinIcon.MAP_MARKER),
                profilStandort
        );
        ort.setAlignItems(Alignment.CENTER);
        ort.getStyle()
                .set("color", sekundaer)
                .set("font-size", "0.8rem")
                .set("margin-top", "12px");

        Div trennlinie = new Div();
        trennlinie.getStyle()
                .set("height", "1px")
                .set("background", rahmen)
                .set("margin", "14px 0");

        HorizontalLayout profilIdTitel = new HorizontalLayout(
                new Span("Profil-ID"),
                new Icon(VaadinIcon.LOCK)
        );
        profilIdTitel.setWidthFull();
        profilIdTitel.setJustifyContentMode(JustifyContentMode.BETWEEN);
        profilIdTitel.getStyle()
                .set("font-size", "0.75rem")
                .set("color", sekundaer);

        profilId = new TextField();
        profilId.setReadOnly(true);
        profilId.setWidthFull();
        styleTextField(profilId);

        Paragraph hinweis = new Paragraph(
                "Die Profil-ID wird automatisch vergeben und kann nicht geändert werden."
        );
        hinweis.getStyle()
                .set("font-size", "0.75rem")
                .set("line-height", "1.4")
                .set("color", sekundaer)
                .set("margin", "8px 0 0");

        VerticalLayout karte = new VerticalLayout(
                kuerzel,
                profilAnzeigename,
                profilVollstaendigerName,
                ort,
                trennlinie,
                profilIdTitel,
                profilId,
                hinweis
        );

        karte.setPadding(true);
        karte.setSpacing(false);
        karte.setWidth("280px");
        karte.setMinWidth("280px");
        styleKarte(karte);

        return karte;
    }

    private void ladeProfilFuerAngemeldetenBenutzer() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("Kein angemeldeter Benutzer gefunden.");
        }

        aktuellerUser = userService
                .findeMitProfilNachUsername(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Angemeldeter Benutzer wurde nicht gefunden."
                        ));

        aktuellesProfil = aktuellerUser.getProfil();

        if (aktuellesProfil != null) {
            vorname.setValue(wertOderLeer(aktuellesProfil.getVorname()));
            nachname.setValue(wertOderLeer(aktuellesProfil.getNachname()));
            anzeigename.setValue(wertOderLeer(aktuellesProfil.getAnzeigename()));
            standort.setValue(wertOderLeer(aktuellesProfil.getStandort()));
            bio.setValue(wertOderLeer(aktuellesProfil.getKurzeBio()));
        }

        aktualisiereProfilkarte();
    }

    @Override
    public void beforeLeave(BeforeLeaveEvent event) {
        if (!profilIstVollstaendigGespeichert()) {
            Notification.show(
                    "Bitte fülle Vorname, Nachname und Anzeigename aus und speichere das Profil."
            );
            event.rerouteTo(ProfilView.class);
        }
    }

    private boolean profilIstVollstaendigGespeichert() {
        return aktuellesProfil != null
                && istGefuellt(aktuellesProfil.getVorname())
                && istGefuellt(aktuellesProfil.getNachname())
                && istGefuellt(aktuellesProfil.getAnzeigename());
    }

    private boolean istGefuellt(String wert) {
        return wert != null && !wert.isBlank();
    }

    private void speichereProfil() {
        String vornameWert = vorname.getValue().trim();
        String nachnameWert = nachname.getValue().trim();
        String anzeigenameWert = anzeigename.getValue().trim();

        if (vornameWert.isBlank()
                || nachnameWert.isBlank()
                || anzeigenameWert.isBlank()) {
            Notification.show(
                    "Vorname, Nachname und Anzeigename sind Pflichtfelder."
            );
            return;
        }

        boolean erstesProfil = aktuellesProfil == null;

        if (erstesProfil) {
            aktuellesProfil = new Profil(
                    null,
                    anzeigenameWert,
                    vornameWert,
                    nachnameWert,
                    bio.getValue(),
                    standort.getValue()
            );
        } else {
            aktuellesProfil.setAnzeigename(anzeigenameWert);
            aktuellesProfil.setVorname(vornameWert);
            aktuellesProfil.setNachname(nachnameWert);
            aktuellesProfil.setKurzeBio(bio.getValue());
            aktuellesProfil.setStandort(standort.getValue());
        }

        aktuellerUser.setProfil(aktuellesProfil);
        userService.save(aktuellerUser);

        aktualisiereProfilkarte();
        Notification.show("Profil wurde gespeichert.");

        if (erstesProfil) {
            getUI().ifPresent(ui -> ui.navigate(""));
        }
    }

    private void aktualisiereProfilkarte() {
        if (profilAnzeigename == null) {
            return;
        }

        String vornameWert = aktuellesProfil == null
                ? ""
                : wertOderLeer(aktuellesProfil.getVorname());
        String nachnameWert = aktuellesProfil == null
                ? ""
                : wertOderLeer(aktuellesProfil.getNachname());
        String anzeigenameWert = aktuellesProfil == null
                ? ""
                : wertOderLeer(aktuellesProfil.getAnzeigename());
        String standortWert = aktuellesProfil == null
                ? ""
                : wertOderLeer(aktuellesProfil.getStandort());

        profilAnzeigename.setText(anzeigenameWert);
        profilVollstaendigerName.setText(
                (vornameWert + " " + nachnameWert).trim()
        );
        profilStandort.setText(standortWert);
        kuerzel.setText(erstelleKuerzel(vornameWert, nachnameWert));

        profilId.setValue(
                aktuellesProfil != null && aktuellesProfil.getProfilId() != null
                        ? aktuellesProfil.getProfilId().toString()
                        : ""
        );
    }

    private TextField erstelleTextfeld(String beschriftung) {
        TextField feld = new TextField(beschriftung);
        feld.setWidthFull();
        styleTextField(feld);
        return feld;
    }

    private String erstelleKuerzel(String vorname, String nachname) {
        String erstes = vorname.isBlank() ? "" : vorname.substring(0, 1);
        String zweites = nachname.isBlank() ? "" : nachname.substring(0, 1);
        return (erstes + zweites).toUpperCase();
    }

    private String wertOderLeer(String wert) {
        return wert == null ? "" : wert;
    }

    private void styleTextField(Component feld) {
        feld.getStyle()
                .set("--lumo-border-radius-m", "6px")
                .set("--lumo-contrast-10pct", rahmen)
                .set("--lumo-primary-color", burgunder);
    }

    private void styleKarte(Component karte) {
        karte.getStyle()
                .set("background", flaeche)
                .set("border", "1px solid " + rahmen)
                .set("border-radius", "8px")
                .set("box-sizing", "border-box");
    }
}