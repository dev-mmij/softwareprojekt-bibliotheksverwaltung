package com.softwareprojekt.gruppe8.konto.views;

import com.softwareprojekt.gruppe8.common.ProfilbildUtil;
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

@Route(value = "mein-konto", layout = MainLayout.class)
@Menu(title = "Mein Profil", order = 500, icon = LineAwesomeIconUrl.USER_SOLID)
@PermitAll
@StyleSheet("context://styles/konto/profil.css")
public class ProfilView extends VerticalLayout implements BeforeLeaveObserver {

    /** Kantenlänge der Profilbild-Vorschau in Pixel. */
    private static final int VORSCHAU_GROESSE = 72;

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

        addClassName("profil-view");
        setWidthFull();
        setPadding(false);
        setSpacing(true);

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
        inhalt.addClassName("inhalt");
        inhalt.setWidthFull();
        inhalt.setPadding(false);
        inhalt.setSpacing(true);
        return inhalt;
    }

    private Component erstelleKopfbereich() {
        H1 titel = new H1("Mein Profil");
        titel.addClassName("seitentitel");

        Paragraph beschreibung = new Paragraph(
                "Ein paar Zeilen über dich und deine Liebe zu Büchern."
        );
        beschreibung.addClassName("seitenuntertitel");

        VerticalLayout bereich = new VerticalLayout(titel, beschreibung);
        bereich.addClassName("ueberschrift");
        bereich.setWidthFull();
        bereich.setPadding(false);
        bereich.setSpacing(false);
        bereich.setAlignItems(Alignment.START);

        return bereich;
    }

    private Component erstelleProfilbereich() {
        AutorAntragCard autorAntragCard =
                new AutorAntragCard(autorVerifizierungService);
        autorAntragCard.setWidthFull();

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
        titel.addClassName("abschnitt-titel");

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

        Button speichern = new Button("Änderungen speichern");
        speichern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        speichern.addClassName("button-primaer");
        speichern.addClickListener(event -> speichereProfil());

        HorizontalLayout aktionen = new HorizontalLayout(speichern);
        aktionen.addClassName("aktions-zeile");
        aktionen.setWidthFull();
        aktionen.setJustifyContentMode(JustifyContentMode.END);

        VerticalLayout karte = new VerticalLayout(
                titel, namen, anzeigename, standort, bio, aktionen
        );

        karte.addClassName("profil-karte");
        karte.setPadding(true);
        karte.setSpacing(true);
        karte.setWidthFull();
        karte.setMaxWidth("680px");

        return karte;
    }

    private VerticalLayout erstelleProfilkarte() {
        profilbildVorschau = new Image();
        profilbildVorschau.setWidth(VORSCHAU_GROESSE + "px");
        profilbildVorschau.setHeight(VORSCHAU_GROESSE + "px");
        profilbildVorschau.addClassName("profilbild-vorschau");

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

                        aktuellesProfil.setProfilbild(verkleinert);
                        userService.save(aktuellerUser);

                        zeigeProfilbild(verkleinert);
                        aktualisiereProfilbildImLayout(verkleinert);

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
        profilbildUpload.setMaxFileSize(
                (int) ProfilbildUtil.MAX_UPLOAD_BYTES
        );
        profilbildUpload.setDropAllowed(false);

        profilAnzeigename = new H3();
        profilAnzeigename.addClassName("profil-anzeigename");

        profilVollstaendigerName = new Span();
        profilVollstaendigerName.addClassName("profil-voller-name");

        profilStandort = new Span();

        HorizontalLayout ort = new HorizontalLayout(
                new Icon(VaadinIcon.MAP_MARKER),
                profilStandort
        );
        ort.addClassName("profil-standort");
        ort.setAlignItems(Alignment.CENTER);

        Div trennlinie = new Div();
        trennlinie.addClassName("trennlinie");

        HorizontalLayout profilIdTitel = new HorizontalLayout(
                new Span("Profil-ID"),
                new Icon(VaadinIcon.LOCK)
        );
        profilIdTitel.addClassName("profil-id-titel");
        profilIdTitel.setWidthFull();
        profilIdTitel.setJustifyContentMode(JustifyContentMode.BETWEEN);

        profilId = new TextField();
        profilId.setReadOnly(true);
        profilId.setWidthFull();

        Paragraph hinweis = new Paragraph(
                "Die Profil-ID wird automatisch vergeben und kann nicht geändert werden."
        );
        hinweis.addClassName("profil-hinweis");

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

        karte.addClassName("profil-karte");
        karte.setPadding(true);
        karte.setSpacing(false);
        karte.setWidth("280px");
        karte.setMinWidth("280px");

        return karte;
    }

    /**
     * Verkleinert ein unterstütztes Bild auf {@link ProfilbildUtil#KANTENLAENGE_GESPEICHERT}
     * Pixel. Nicht-quadratische Bilder werden mittig beschnitten, nicht verzerrt.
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

        int kante = ProfilbildUtil.KANTENLAENGE_GESPEICHERT;

        // Kürzere Seite auf die Zielkante bringen, längere bleibt zunächst größer
        double skalierung = (double) kante
                / Math.min(quelle.getWidth(), quelle.getHeight());
        int breite = (int) Math.round(quelle.getWidth() * skalierung);
        int hoehe = (int) Math.round(quelle.getHeight() * skalierung);

        BufferedImage ziel = new BufferedImage(kante, kante, bildTyp);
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
            // Mittelpunkt des skalierten Bildes auf den Mittelpunkt der Zielkante legen
            g.drawImage(
                    quelle,
                    (kante - breite) / 2,
                    (kante - hoehe) / 2,
                    breite,
                    hoehe,
                    null
            );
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
        if (bild == null || bild.length == 0) {
            throw new IOException("Keine Bilddaten vorhanden.");
        }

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

        MainLayout layout = findeLayout();

        if (layout != null) {
            layout.aktualisiereBenutzer(aktuellerUser);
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

        zeigeProfilbild(bild);
        aktualisiereProfilbildImLayout(bild);

        profilId.setValue(
                aktuellesProfil != null && aktuellesProfil.getProfilId() != null
                        ? aktuellesProfil.getProfilId().toString()
                        : ""
        );
    }

    private void aktualisiereProfilbildImLayout(byte[] bild) {
        MainLayout layout = findeLayout();

        if (layout != null) {
            layout.aktualisiereProfilbild(bild, contentTypOderNull(bild));
        }
    }

    /**
     * Findet das umgebende Hauptlayout über die UI. Die Hierarchie über
     * {@code getParent()} liefert es nicht zuverlässig, weil die View hinter
     * einem Router-Wrapper liegt.
     *
     * @return Layout oder {@code null}, wenn es noch nicht in der UI hängt
     */
    private MainLayout findeLayout() {
        return getUI()
                .map(ui -> ui.getChildren()
                        .filter(MainLayout.class::isInstance)
                        .map(MainLayout.class::cast)
                        .findFirst()
                        .orElse(null))
                .orElse(null);
    }

    /**
     * Ermittelt den MIME-Typ oder {@code null}, wenn kein Bild vorhanden ist.
     * Die Nullprüfung verhindert, dass {@link ImageIO} mit einem leeren Array
     * aufgerufen wird.
     */
    private String contentTypOderNull(byte[] bild) {
        if (bild == null || bild.length == 0) {
            return null;
        }

        try {
            return ermittleContentType(bild);
        } catch (IOException e) {
            return null;
        }
    }

    private void zeigeProfilbild(byte[] bild) {
        boolean hatBild = bild != null && bild.length > 0;

        profilbildVorschau.setSrc(ProfilbildUtil.dataUrl(
                bild,
                contentTypOderNull(bild),
                aktuellesProfil == null ? null : aktuellesProfil.getVorname(),
                aktuellesProfil == null ? null : aktuellesProfil.getNachname(),
                VORSCHAU_GROESSE
        ));
        profilbildVorschau.setAlt(hatBild ? "Profilbild" : "Initialen");
    }

    private TextField erstelleTextfeld(String beschriftung) {
        TextField feld = new TextField(beschriftung);
        feld.setWidthFull();
        return feld;
    }

    private String wertOderLeer(String wert) {
        return wert == null ? "" : wert;
    }
}
