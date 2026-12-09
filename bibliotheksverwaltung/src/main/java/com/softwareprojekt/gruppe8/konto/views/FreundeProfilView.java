package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Base64;
import java.util.Locale;

@PermitAll
@Route(value = "freunde-profil", layout = MainLayout.class)
public class FreundeProfilView extends VerticalLayout
        implements HasUrlParameter<Long> {

    private static final String BURGUNDER = "#7A2E3A";
    private static final String TEXT = "var(--readly-text)";
    private static final String SEKUNDAER = "var(--readly-text-sekundaer)";
    private static final String FLAECHE = "var(--readly-flaeche)";
    private static final String RAHMEN = "var(--readly-rahmen)";

    private final UserRepository userRepository;
    private final FreundschaftRepository freundschaftRepository;

    public FreundeProfilView(
            UserRepository userRepository,
            FreundschaftRepository freundschaftRepository
    ) {
        this.userRepository = userRepository;
        this.freundschaftRepository = freundschaftRepository;

        setWidthFull();
        setPadding(true);
        setSpacing(true);

        getStyle()
                .set("max-width", "1000px")
                .set("margin", "0 auto")
                .set("box-sizing", "border-box");
    }

    @Override
    public void setParameter(
            BeforeEvent event,
            @OptionalParameter Long freundId
    ) {
        removeAll();

        if (freundId == null) {
            zeigeFehler("Es wurde kein Profil ausgewählt.");
            return;
        }

        try {
            User aktuellerUser = ladeAngemeldetenBenutzer();

            User freund = userRepository.findById(freundId)
                    .orElse(null);

            if (freund == null) {
                zeigeFehler("Dieser Nutzer wurde nicht gefunden.");
                return;
            }

            if (aktuellerUser.getId().equals(freund.getId())) {
                zeigeFehler("Dein eigenes Profil findest du unter „Mein Profil“.");
                return;
            }

            boolean sindFreunde =
                    freundschaftRepository
                            .existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
                                    aktuellerUser,
                                    freund,
                                    freund,
                                    aktuellerUser
                            );

            if (!sindFreunde) {
                zeigeFehler(
                        "Dieses Profil ist nur für bestätigte Freunde sichtbar."
                );
                return;
            }

            add(erstelleProfil(freund));
        } catch (RuntimeException e) {
            zeigeFehler("Das Profil konnte nicht geladen werden.");
        }
    }

    private Component erstelleProfil(User freund) {
        Profil profil = freund.getProfil();

        String anzeigename = profil == null
                ? ""
                : wertOderLeer(profil.getAnzeigename());

        String vorname = profil == null
                ? ""
                : wertOderLeer(profil.getVorname());

        String nachname = profil == null
                ? ""
                : wertOderLeer(profil.getNachname());

        String standort = profil == null
                ? ""
                : wertOderLeer(profil.getStandort());

        String bio = profil == null
                ? ""
                : wertOderLeer(profil.getKurzeBio());

        H1 titel = new H1("Freundesprofil");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", TEXT)
                .set("margin", "0");

        Paragraph beschreibung = new Paragraph(
                "Ein kleiner Einblick in das Profil deines Freundes."
        );
        beschreibung.getStyle()
                .set("color", SEKUNDAER)
                .set("margin", "0");

        VerticalLayout kopfbereich = new VerticalLayout(titel, beschreibung);
        kopfbereich.setPadding(false);
        kopfbereich.setSpacing(false);

        Image profilbild = erstelleProfilbild(profil, vorname, nachname);

        String angezeigterName = anzeigename.isBlank()
                ? "Nutzer"
                : anzeigename;

        H2 name = new H2(angezeigterName);
        name.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", TEXT)
                .set("margin", "0");

        VerticalLayout identitaet = new VerticalLayout(name);
        identitaet.setPadding(false);
        identitaet.setSpacing(false);

        String vollstaendigerName = (vorname + " " + nachname).trim();
        if (!vollstaendigerName.isBlank()) {
            Span echterName = new Span(vollstaendigerName);
            echterName.getStyle().set("color", SEKUNDAER);
            identitaet.add(echterName);
        }

        HorizontalLayout profilkopf = new HorizontalLayout(
                profilbild,
                identitaet
        );
        profilkopf.setAlignItems(Alignment.CENTER);
        profilkopf.setSpacing(true);

        VerticalLayout karte = new VerticalLayout(
                profilkopf,
                erstelleAbschnitt("Über mich", bio),
                erstelleAbschnitt(
                        "Standort",
                        standort.isBlank() ? "Nicht angegeben" : standort
                )
        );
        karte.setPadding(true);
        karte.setSpacing(true);
        karte.setWidthFull();
        karte.getStyle()
                .set("background", FLAECHE)
                .set("border", "1px solid " + RAHMEN)
                .set("border-radius", "16px")
                .set("box-sizing", "border-box");

        return new VerticalLayout(kopfbereich, karte);
    }

    private Image erstelleProfilbild(
            Profil profil,
            String vorname,
            String nachname
    ) {
        Image bild = new Image();
        bild.setWidth("96px");
        bild.setHeight("96px");
        bild.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("background", "#F1E3E0")
                .set("flex", "0 0 96px");

        byte[] daten = profil == null ? null : profil.getProfilbild();

        if (daten != null && daten.length > 0) {
            bild.setSrc(
                    "data:image/jpeg;base64,"
                            + Base64.getEncoder().encodeToString(daten)
            );
            bild.setAlt("Profilbild");
        } else {
            String kuerzel = erstelleKuerzel(vorname, nachname);
            bild.setSrc(erstelleKuerzelSvg(kuerzel));
            bild.setAlt(kuerzel.isBlank() ? "Kein Profilbild" : kuerzel);
        }

        return bild;
    }

    private VerticalLayout erstelleAbschnitt(String titel, String inhalt) {
        H2 ueberschrift = new H2(titel);
        ueberschrift.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("font-size", "1.1rem")
                .set("color", TEXT)
                .set("margin", "0");

        Paragraph text = new Paragraph(
                inhalt.isBlank() ? "Keine Angabe" : inhalt
        );
        text.getStyle()
                .set("color", inhalt.isBlank() ? SEKUNDAER : TEXT)
                .set("white-space", "pre-wrap")
                .set("overflow-wrap", "anywhere")
                .set("margin", "0");

        VerticalLayout abschnitt = new VerticalLayout(ueberschrift, text);
        abschnitt.setPadding(false);
        abschnitt.setSpacing(false);
        return abschnitt;
    }

    private void zeigeFehler(String meldung) {
        H1 titel = new H1("Profil nicht verfügbar");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", TEXT);

        Paragraph text = new Paragraph(meldung);
        text.getStyle().set("color", SEKUNDAER);

        add(titel, text);
    }

    private User ladeAngemeldetenBenutzer() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication.getName() == null
                || authentication.getName().isBlank()
                || "anonymousUser".equals(authentication.getName())) {
            throw new IllegalStateException("Du musst angemeldet sein.");
        }

        return userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Angemeldeter Benutzer wurde nicht gefunden."
                        ));
    }

    private String wertOderLeer(String wert) {
        return wert == null ? "" : wert.trim();
    }

    private String erstelleKuerzel(String vorname, String nachname) {
        String erstes = vorname.isBlank() ? "" : vorname.substring(0, 1);
        String zweites = nachname.isBlank() ? "" : nachname.substring(0, 1);
        return (erstes + zweites).toUpperCase(Locale.ROOT);
    }

    private String erstelleKuerzelSvg(String kuerzel) {
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' "
                + "width='96' height='96' viewBox='0 0 96 96'>"
                + "<circle cx='48' cy='48' r='48' fill='#F1E3E0'/>"
                + "<text x='48' y='49' text-anchor='middle' "
                + "dominant-baseline='middle' font-family='Arial, sans-serif' "
                + "font-size='29' font-weight='600' fill='" + BURGUNDER + "'>"
                + kuerzel
                + "</text></svg>";

        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(
                svg.getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );
    }
}