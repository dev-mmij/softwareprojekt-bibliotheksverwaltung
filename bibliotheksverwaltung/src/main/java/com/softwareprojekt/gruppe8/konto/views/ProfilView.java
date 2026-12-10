package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.UserService;
import com.softwareprojekt.gruppe8.katalog.service.AutorVerifizierungService;
import com.softwareprojekt.gruppe8.katalog.views.components.autor.AutorAntragCard;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.router.BeforeLeaveEvent;
import com.vaadin.flow.router.BeforeLeaveObserver;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.server.streams.UploadHandler;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;

@Route(value = "mein-konto", layout = MainLayout.class)
@Menu(title = "Mein Profil", order = 500, icon = LineAwesomeIconUrl.USER_SOLID)
@StyleSheet("./styles/katalog/admin-autoren.css")
@PermitAll
public class ProfilView extends VerticalLayout implements BeforeLeaveObserver {

    /** Breite des zentrierten Inhaltsbereichs unter der Überschrift. */
    private static final String INHALT_MAX_BREITE = "1200px";

    private final String burgunder = "#7A2E3A";
    private final String text = "var(--readly-text)";
    private final String sekundaer = "var(--readly-text-sekundaer)";
    private final String flaeche = "var(--readly-flaeche)";
    private final String rahmen = "var(--readly-rahmen)";

    private final UserService userService;
    private final AutorVerifizierungService autorVerifizierungService;

    private User aktuellerUser;
    private Profil aktuellesProfil;

    private TextField vorname;
    private TextField nachname;
    private TextField anzeigename;
    private TextField standort;
    private TextArea bio;

    private Image profilbildVorschau;
    private H3 profilAnzeigename;
    private Span profilVollstaendigerName;
    private Span profilStandort;
    private TextField profilId;

    private boolean profilMeldungWirdAngezeigt;
    private Notification profilMeldung;

    public ProfilView(
            UserService userService,
            AutorVerifizierungService autorVerifizierungService
    ) {
        this.userService = userService;
        this.autorVerifizierungService = autorVerifizierungService;

        setWidthFull();
        setPadding(false);
        setSpacing(true);

        getStyle()
                .set("box-sizing", "border-box")
                .set("width", "100%")
                .set("max-width", "none")
                .set("margin", "0")
                .set("padding", "24px 24px 32px 24px")
                .set("background", "#F7F0E7");

        add(erstelleKopfbereich(), erstelleInhalt());
        ladeProfilFuerAngemeldetenBenutzer();
    }

    /**
     * Fasst den eigentlichen Profilbereich in einem eigenen, zentrierten Block
     * zusammen. Die Überschrift bleibt davon unberührt und beginnt links.
     *
     * @return zentrierter Inhaltsbereich
     */
    private Component erstelleInhalt() {
        VerticalLayout inhalt = new VerticalLayout(erstelleProfilbereich());
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);
        inhalt.getStyle()
                .set("box-sizing", "border-box")
                .set("max-width", INHALT_MAX_BREITE)
                .set("margin", "0 auto");
        return inhalt;
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Mein Profil");
        titel.getStyle()
                .set("font-family", "var(--readly-schrift-ueberschrift)")
                .set("color", text)
                .set("margin", "0")
                .set("text-align", "left");

        Paragraph beschreibung = new Paragraph(
                "Ein paar Zeilen über dich und deine Liebe zu Büchern."
        );
        beschreibung.getStyle()
                .set("color", sekundaer)
                .set("margin", "0")
                .set("text-align", "left");

        VerticalLayout bereich = new VerticalLayout(titel, beschreibung);
        bereich.setWidthFull();
        bereich.setPadding(false);
        bereich.setSpacing(false);
        bereich.setAlignItems(Alignment.START);
        bereich.getStyle().set("text-align", "left");

        return bereich;
    }

    private Component erstelleProfilbereich() {
        AutorAntragCard autorAntragCard =
                new AutorAntragCard(autorVerifizierungService);
        autorAntragCard.setWidthFull();
        autorAntragCard.getStyle().set("box-sizing", "border-box");

        VerticalLayout linkeSpalte = new VerticalLayout(
                erstellePersoenlicheAngaben(),
                autorAntragCard
        );
        linkeSpalte.setPadding(false);
        linkeSpalte.setSpacing(true);
        linkeSpalte.setWidthFull();
        linkeSpalte.setMaxWidth("680px");

        HorizontalLayout bereich = new HorizontalLayout(
                linkeSpalte,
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
        profilbildVorschau = new Image();
        profilbildVorschau.setWidth("72px");
        profilbildVorschau.setHeight("72px");
        profilbildVorschau.getStyle()
                .set("border-radius", "50%")
                .set("object-fit", "cover")
                .set("background", "#F1E3E0")
                .set("cursor", "pointer");

        Upload profilbildUpload = new Upload(
                UploadHandler.inMemory((metadata, bild) -> {
                    if (aktuellesProfil == null) {
                        Notification.show(
                                "Bitte speichere zuerst deine persönlichen Angaben."
                        );
                        return;
                    }

                    try {
                        byte[] verkleinert = verkleinereBild(bild);
                        String contentType = ermittleContentType(verkleinert);

                        aktuellesProfil.setProfilbild(verkleinert);
                        userService.save(aktuellerUser);

                        zeigeProfilbild(verkleinert, contentType);
                        aktualisiereProfilbildImLayout(
                                verkleinert,
                                contentType
                        );

                        Notification.show("Profilbild wurde gespeichert.");
                    } catch (IOException e) {
                        Notification.show(
                                "Das Profilbild konnte nicht verarbeitet werden. "
                                        + "Bitte lade ein PNG- oder JPEG-Bild hoch."
                        );
                    }
                })
        );

        profilbildUpload.setUploadButton(profilbildVorschau);
        profilbildUpload.setAcceptedFileTypes(
                "image/png", "image/jpeg"
        );
        profilbildUpload.setMaxFileSize(5 * 1024 * 1024);
        profilbildUpload.setDropAllowed(false);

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
                profilbildUpload,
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

    /**
     * Verkleinert ein unterstütztes Bild auf exakt 256 × 256 Pixel.
     * Nicht-quadratische Bilder werden dabei auf das Quadrat verzerrt.
     */
    private byte[] verkleinereBild(byte[] original) throws IOException {
        BufferedImage quelle = ImageIO.read(
                new ByteArrayInputStream(original)
        );

        if (quelle == null) {
            throw new IOException("Nicht unterstütztes Bildformat.");
        }

        boolean hatTransparenz = quelle.getColorModel().hasAlpha();
        int bildTyp = hatTransparenz
                ? BufferedImage.TYPE_INT_ARGB
                : BufferedImage.TYPE_INT_RGB;

        BufferedImage ziel = new BufferedImage(256, 256, bildTyp);
        Graphics2D g = ziel.createGraphics();

        try {
            g.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BICUBIC
            );
            g.setRenderingHint(
                    RenderingHints.KEY_RENDERING,
                    RenderingHints.VALUE_RENDER_QUALITY
            );
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g.drawImage(quelle, 0, 0, 256, 256, null);
        } finally {
            g.dispose();
        }

        String format = hatTransparenz ? "png" : "jpg";

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            if (!ImageIO.write(ziel, format, out)) {
                throw new IOException("Bildformat kann nicht geschrieben werden.");
            }
            return out.toByteArray();
        }
    }

    private String ermittleContentType(byte[] bild) throws IOException {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bild));
        if (image == null) {
            throw new IOException("Bild konnte nicht gelesen werden.");
        }

        return image.getColorModel().hasAlpha()
                ? "image/png"
                : "image/jpeg";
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
                .findeMitProfilNachEmail(authentication.getName())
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
        if (profilIstVollstaendigGespeichert()) {
            return;
        }

        event.rerouteTo(ProfilView.class);

        if (profilMeldungWirdAngezeigt) {
            return;
        }

        profilMeldungWirdAngezeigt = true;

        profilMeldung = new Notification(
                "Bitte fülle Vorname, Nachname und Anzeigename aus und speichere das Profil."
        );
        profilMeldung.setDuration(5000);
        profilMeldung.addOpenedChangeListener(change -> {
            if (!change.isOpened()) {
                profilMeldungWirdAngezeigt = false;
            }
        });
        profilMeldung.open();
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

        Component parent = getParent().orElse(null);
        while (parent != null && !(parent instanceof MainLayout)) {
            parent = parent.getParent().orElse(null);
        }

        if (parent instanceof MainLayout layout) {
            layout.aktualisiereAnzeigename(anzeigenameWert);
        }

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

        byte[] bild = aktuellesProfil == null
                ? null
                : aktuellesProfil.getProfilbild();

        zeigeProfilbild(bild, "image/jpeg");
        aktualisiereProfilbildImLayout(bild, "image/jpeg");

        profilId.setValue(
                aktuellesProfil != null && aktuellesProfil.getProfilId() != null
                        ? aktuellesProfil.getProfilId().toString()
                        : ""
        );
    }

    private void aktualisiereProfilbildImLayout(
            byte[] bild,
            String contentType
    ) {
        getParent()
                .filter(MainLayout.class::isInstance)
                .map(MainLayout.class::cast)
                .ifPresent(layout ->
                        layout.aktualisiereProfilbild(bild, contentType)
                );
    }

    private void zeigeProfilbild(byte[] bild, String contentType) {
        if (bild == null || bild.length == 0) {
            String vornameWert = aktuellesProfil == null
                    ? ""
                    : wertOderLeer(aktuellesProfil.getVorname());
            String nachnameWert = aktuellesProfil == null
                    ? ""
                    : wertOderLeer(aktuellesProfil.getNachname());

            String kuerzel = erstelleKuerzel(vornameWert, nachnameWert);

            String svg = "<svg xmlns='http://www.w3.org/2000/svg' "
                    + "width='72' height='72' viewBox='0 0 72 72'>"
                    + "<circle cx='36' cy='36' r='36' fill='#D1D5DB'/>"
                    + "<text x='36' y='37' text-anchor='middle' "
                    + "dominant-baseline='middle' font-family='Arial, sans-serif' "
                    + "font-size='23' font-weight='600' fill='#7A2E3A'>"
                    + kuerzel
                    + "</text></svg>";

            String svgBase64 = Base64.getEncoder().encodeToString(
                    svg.getBytes(java.nio.charset.StandardCharsets.UTF_8)
            );

            profilbildVorschau.setSrc(
                    "data:image/svg+xml;base64," + svgBase64
            );
            profilbildVorschau.setAlt(
                    kuerzel.isBlank()
                            ? "Profilbild hochladen"
                            : "Initialen " + kuerzel
            );
            return;
        }

        String typ = contentType == null || contentType.isBlank()
                ? "image/jpeg"
                : contentType;

        profilbildVorschau.setSrc(
                "data:" + typ + ";base64,"
                        + Base64.getEncoder().encodeToString(bild)
        );
        profilbildVorschau.setAlt("Profilbild");
    }

    private String erstelleKuerzel(String vorname, String nachname) {
        String erstes = vorname.isBlank() ? "" : vorname.substring(0, 1);
        String zweites = nachname.isBlank() ? "" : nachname.substring(0, 1);
        return (erstes + zweites).toUpperCase();
    }

    private TextField erstelleTextfeld(String beschriftung) {
        TextField feld = new TextField(beschriftung);
        feld.setWidthFull();
        styleTextField(feld);
        return feld;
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