package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.FreundschaftRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.dependency.StyleSheet;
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

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;

@PermitAll
@Route(value = "freunde-profil", layout = MainLayout.class)
@StyleSheet("context://styles/konto/profil.css")
public class FreundeProfilView extends VerticalLayout
        implements HasUrlParameter<Long> {

    /** Primaerfarbe fuer das Avatar-SVG; muss als String vorliegen. */
    private static final String PRIMAER = "#7A2E3A";

    private final UserRepository userRepository;
    private final FreundschaftRepository freundschaftRepository;

    public FreundeProfilView(
            UserRepository userRepository,
            FreundschaftRepository freundschaftRepository
    ) {
        this.userRepository = userRepository;
        this.freundschaftRepository = freundschaftRepository;

        addClassName("profil-view");
        setWidthFull();
        setPadding(true);
        setSpacing(true);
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
        titel.addClassName("seitentitel");

        Paragraph beschreibung = new Paragraph(
                "Ein kleiner Einblick in das Profil deines Freundes."
        );
        beschreibung.addClassName("seitenuntertitel");

        VerticalLayout kopfbereich = new VerticalLayout(titel, beschreibung);
        kopfbereich.setPadding(false);
        kopfbereich.setSpacing(false);

        Image profilbild = erstelleProfilbild(profil, vorname, nachname);

        String angezeigterName = anzeigenameOderNutzer(anzeigename);

        H2 name = new H2(angezeigterName);
        name.addClassName("profil-anzeigename");

        VerticalLayout identitaet = new VerticalLayout(name);
        identitaet.setPadding(false);
        identitaet.setSpacing(false);

        String vollstaendigerName = (vorname + " " + nachname).trim();
        if (!vollstaendigerName.isBlank()) {
            Span echterName = new Span(vollstaendigerName);
            echterName.addClassName("profil-voller-name");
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
        karte.addClassName("profil-karte");
        karte.addClassName("konto-karte-gross");
        karte.setPadding(true);
        karte.setSpacing(true);
        karte.setWidthFull();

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
        bild.addClassName("profilbild-vorschau");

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
        ueberschrift.addClassName("abschnitt-titel");

        Paragraph text = new Paragraph(
                inhalt.isBlank() ? "Keine Angabe" : inhalt
        );
        // Die Farbe haengt vom Inhalt ab und bleibt deshalb in Java.
        text.addClassName(
                inhalt.isBlank() ? "konto-text-sekundaer" : "konto-text"
        );

        VerticalLayout abschnitt = new VerticalLayout(ueberschrift, text);
        abschnitt.setPadding(false);
        abschnitt.setSpacing(false);
        return abschnitt;
    }

    private void zeigeFehler(String meldung) {
        H1 titel = new H1("Profil nicht verfügbar");
        titel.addClassName("seitentitel");

        Paragraph text = new Paragraph(meldung);
        text.addClassName("seitenuntertitel");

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

    /** Liefert den Wert getrimmt oder einen leeren String. */
    static String wertOderLeer(String wert) {
        return wert == null ? "" : wert.trim();
    }

    /** Faellt auf einen neutralen Namen zurueck, wenn keiner gesetzt ist. */
    static String anzeigenameOderNutzer(String anzeigename) {
        return anzeigename == null || anzeigename.isBlank()
                ? "Nutzer"
                : anzeigename;
    }

    /** Bildet die Initialen. Fehlende Teile werden weggelassen. */
    static String erstelleKuerzel(String vorname, String nachname) {
        String erstes = vorname == null || vorname.isBlank()
                ? ""
                : vorname.substring(0, 1);
        String zweites = nachname == null || nachname.isBlank()
                ? ""
                : nachname.substring(0, 1);
        return (erstes + zweites).toUpperCase(Locale.ROOT);
    }

    static String erstelleKuerzelSvg(String kuerzel) {
        String svg = "<svg xmlns='http://www.w3.org/2000/svg' "
                + "width='96' height='96' viewBox='0 0 96 96'>"
                + "<circle cx='48' cy='48' r='48' fill='#F1E3E0'/>"
                + "<text x='48' y='49' text-anchor='middle' "
                + "dominant-baseline='middle' font-family='Arial, sans-serif' "
                + "font-size='29' font-weight='600' fill='" + PRIMAER + "'>"
                + kuerzel
                + "</text></svg>";

        return "data:image/svg+xml;base64,"
                + Base64.getEncoder().encodeToString(
                svg.getBytes(StandardCharsets.UTF_8)
        );
    }
}
