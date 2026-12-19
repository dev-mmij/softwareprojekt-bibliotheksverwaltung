package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungDto;
import com.softwareprojekt.gruppe8.empfehlung.dto.GenreAuswahlDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungService;
import com.softwareprojekt.gruppe8.empfehlung.service.LieblingsgenreService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.ClientCallable;
import com.vaadin.flow.component.ComponentUtil;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.Hr;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import jakarta.annotation.security.PermitAll;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Startseite mit den persönlichen Buchempfehlungen. Die Empfehlungen werden als Karten
 * untereinander angezeigt, die einzeln durchgescrollt werden. Kurz vor dem Ende der geladenen Karten
 * wird automatisch die nächste Empfehlungsrunde nachgeladen.
 * <p>
 * Hat der Benutzer noch keine Lieblingsgenres gewählt, wird zuerst die Genreauswahl angezeigt.
 * Außerdem kann er seine Lieblingsgenres ändern und seinen Verlauf zurücksetzen.
 *
 * @author Niklas Prell
 */
@PageTitle("Für dich")
@Route("fuer-dich")
@RouteAlias("")
@Menu(order = 0, icon = LineAwesomeIconUrl.STAR)
@PermitAll
@StyleSheet("styles/empfehlung/empfehlung.css")
public class EmpfehlungView extends VerticalLayout {

    /**
     * Protokolliert Fehler, die beim Laden oder Speichern auftreten
     */
    private static final Logger LOG = LoggerFactory.getLogger(EmpfehlungView.class);
    /**
     * Abstand zum Ende einer Runde für das Nachladen.
     */
    private static final int NEULADE_POSITION_VOR_ENDE = 2;
    /**
     * Schlüssel, unter dem die zuletzt geöffnete Empfehlung für den aktuellen Browser-Tab gemerkt wird.
     */
    private static final String GEOEFFNETE_EMPFEHLUNG = "geoeffneteEmpfehlung";

    private final EmpfehlungService empfehlungService;
    private final LieblingsgenreService lieblingsgenreService;
    private final Optional<User> benutzer;
    private Div kartenbereich;
    private final Map<Long, List<Empfehlungskarte>> kartenZuBuch = new HashMap<>();
    /**
     * Gibt an, ob der Browser gerade eine neue Runde anfordern darf. Wird beim Beobachten einer Karte
     * gesetzt und bei der Anforderung zurückgesetzt, damit pro Runde nur einmal eine neue Runde generiert wird.
     */
    private boolean nachladenErlaubt;

    /**
     * Erzeugt die Empfehlungsseite. Ist der Benutzer angemeldet, werden Seitenkopf, Kartenbereich und Navigation
     * aufgebaut und anschließend entweder die Genreauswahl oder die Empfehlungen angezeigt.
     *
     * @param empfehlungService     Service zum Laden und Bewerten der Empfehlungen
     * @param lieblingsgenreService Service für die Lieblingsgenres
     * @param authenticatedUser     liefert den angemeldeten Benutzer
     */
    public EmpfehlungView(EmpfehlungService empfehlungService, LieblingsgenreService lieblingsgenreService, AuthenticatedUser authenticatedUser) {
        this.empfehlungService = empfehlungService;
        this.lieblingsgenreService = lieblingsgenreService;
        benutzer = authenticatedUser.get();
        nachladenErlaubt = false;
        setSizeFull();
        addClassName("empfehlung-view");

        if (benutzer.isPresent()) {
            // Überschrift
            H2 ueberschrift = new H2("Für dich");
            ueberschrift.addClassName("seiten-titel");
            Paragraph seitenBeschreibung = new Paragraph("Entdecke Bücher, die dir gefallen könnten!");
            seitenBeschreibung.addClassName("seiten-beschreibung");
            Div seitenkopfText = new Div(ueberschrift, seitenBeschreibung);

            // Buttons im Kopfbereich der Seite
            Button lieblingsgenresAendern = new Button("Lieblingsgenres ändern", new Icon(VaadinIcon.SLIDERS));
            lieblingsgenresAendern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            lieblingsgenresAendern.addClickListener(e -> oeffneLieblingsgenreAenderung());
            Button verlaufZuruecksetzen = new Button(new Icon(VaadinIcon.TIME_BACKWARD));
            verlaufZuruecksetzen.setTooltipText("Verlauf zurücksetzen");
            verlaufZuruecksetzen.setAriaLabel("Verlauf zurücksetzen"); // Barrierefreiheit
            verlaufZuruecksetzen.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            verlaufZuruecksetzen.addClickListener(e -> oeffneVerlaufZuruecksetzen());
            Div seitenkopfButtons = new Div(lieblingsgenresAendern, verlaufZuruecksetzen);
            seitenkopfButtons.addClassName("seitenkopf-buttons");

            Div seitenkopf = new Div(seitenkopfText, seitenkopfButtons);
            seitenkopf.addClassName("seitenkopf");

            // Empfehlungskarten
            kartenbereich = new Div();
            kartenbereich.addClassName("kartenbereich");

            // Navigationsbutton
            Button scrollNachOben = new Button(new Icon(VaadinIcon.CHEVRON_UP));
            scrollNachOben.addThemeVariants(ButtonVariant.LUMO_ICON);
            scrollNachOben.addClassName("navigation-button");
            scrollNachOben.setTooltipText("Vorheriges Buch");
            scrollNachOben.setAriaLabel("Vorheriges Buch"); // Barrierefreiheit
            scrolltBeiKlick(scrollNachOben, -1);

            Button scrollNachUnten = new Button(new Icon(VaadinIcon.CHEVRON_DOWN));
            scrollNachUnten.addThemeVariants(ButtonVariant.LUMO_ICON);
            scrollNachUnten.addClassName("navigation-button");
            scrollNachUnten.setTooltipText("Nächstes Buch");
            scrollNachUnten.setAriaLabel("Nächstes Buch"); // Barrierefreiheit
            scrolltBeiKlick(scrollNachUnten, 1);

            Div navigationsleiste = new Div(scrollNachOben, scrollNachUnten);
            navigationsleiste.addClassName("navigationsleiste");

            // Inhaltsbereich
            Div inhalt = new Div(kartenbereich, navigationsleiste);
            inhalt.addClassName("inhalt");

            // Hinzufügen aller Elemente
            add(seitenkopf, inhalt);
            setFlexGrow(1, inhalt);

            try {
                if (lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get()).isEmpty()) {
                    oeffneLieblingsgenreOnboarding();
                } else {
                    zeigeEmpfehlungen();
                }
            } catch (RuntimeException e) {
                zeigeFehler("Deine Lieblingsgenres konnten nicht geladen werden. Lade die Seite neu, um es erneut zu versuchen.", e);
            }
        } else {
            add(new Paragraph("Bitte melde dich an, um Empfehlungen zu sehen."));
        }
    }

    /**
     * Zeigt beim Öffnen der Seite die zuletzt erhaltenen Empfehlungen an. Gibt es noch keine,
     * wird direkt eine neue Runde erzeugt.
     */
    private void zeigeEmpfehlungen() {
        List<EmpfehlungDto> letzteEmpfehlungen;
        try {
            letzteEmpfehlungen = ladeGespeicherteEmpfehlungen();
        } catch (RuntimeException e) {
            zeigeFehler("Deine Empfehlungen konnten nicht geladen werden. Lade die Seite neu, um es erneut zu versuchen.", e);
            return; // Abbruch der Methode
        }
        if (letzteEmpfehlungen.isEmpty()) {
            ladeNaechsteRunde();
        } else {
            zeigeKarten(letzteEmpfehlungen);
        }
    }

    /**
     * Lädt die gespeicherten Empfehlungen. Kommt der Benutzer von der Detailseite eines Buches zurück,
     * beginnen sie bei der dort geöffneten Empfehlung.
     *
     * @return anzuzeigende Empfehlungen
     */
    private List<EmpfehlungDto> ladeGespeicherteEmpfehlungen() {
        UI ui = UI.getCurrent();
        Long geoeffneteId = (Long) ComponentUtil.getData(ui, GEOEFFNETE_EMPFEHLUNG);
        ComponentUtil.setData(ui, GEOEFFNETE_EMPFEHLUNG, null); // Löscht die zwischengespeicherte ID
        return geoeffneteId == null ? empfehlungService.ladeLetzteEmpfehlungen(benutzer.get())
                : empfehlungService.ladeEmpfehlungenAb(benutzer.get(), geoeffneteId);
    }

    /**
     * Erzeugt die nächste Empfehlungsrunde und hängt ihre Karten an den Kartenbereich. Gibt es keine Empfehlungen mehr,
     * wird stattdessen ein entsprechender Hinweis angezeigt.
     * Schlägt das Laden fehl, wird eine Fehlermeldung angezeigt.
     */
    private void ladeNaechsteRunde() {
        List<EmpfehlungDto> empfehlungen;
        try {
            empfehlungen = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer.get());
        } catch (RuntimeException e) {
            zeigeFehler("Neue Empfehlungen konnten nicht geladen werden. Lade die Seite neu, um es erneut zu versuchen.", e);
            return; // Abbruch der Methode
        }
        if (!empfehlungen.isEmpty()) {
            zeigeKarten(empfehlungen);
        } else {
            String anzeigeText = kartenbereich.getComponentCount() == 0 ? "Aktuell gibt es keine Empfehlungen für dich." : "Keine weiteren Empfehlungen verfügbar.";
            Paragraph hinweis = new Paragraph(anzeigeText);
            hinweis.addClassName("empfehlungen-hinweis");
            hinweis.getElement().setAttribute("role", "status"); // Barrierefreiheit: Screenreader liest Hinweis, sobald dieser sichtbar ist
            kartenbereich.add(hinweis);
        }
    }

    /**
     * Erzeugt für jede Empfehlung eine Karte und hängt sie an den Kartenbereich an. Die Karte an der
     * {@value #NEULADE_POSITION_VOR_ENDE} Position(en) vor dem Ende wird beobachtet, um rechtzeitig die
     * nächste Runde nachzuladen.
     *
     * @param empfehlungen anzuzeigende Empfehlungen in der Reihenfolge ihrer Position
     */
    private void zeigeKarten(List<EmpfehlungDto> empfehlungen) {
        for (int i = 0; i < empfehlungen.size(); i++) {
            EmpfehlungDto aktuelleEmpfehlung = empfehlungen.get(i);
            Empfehlungskarte karte = new Empfehlungskarte(
                    aktuelleEmpfehlung,
                    feedback -> feedbackErhalten(aktuelleEmpfehlung, feedback),
                    istGespeichert -> speichernKlickErhalten(aktuelleEmpfehlung, istGespeichert),
                    empfehlungId -> ComponentUtil.setData(UI.getCurrent(), GEOEFFNETE_EMPFEHLUNG, empfehlungId));

            // Math.max soll verhindern, dass eine negative Position entsteht,
            // wenn eine Runde weniger Karten hat als der Abstand zum Ende groß ist
            if (i == Math.max(0, empfehlungen.size() - NEULADE_POSITION_VOR_ENDE)) {
                beobachte(karte);
            }
            kartenbereich.add(karte);
            // Ein Buch kann mehrfach vorkommen. Daher werden alle seine Karten gemerkt, um sie gemeinsam zu aktualisieren
            kartenZuBuch.computeIfAbsent(aktuelleEmpfehlung.buchId(), id -> new ArrayList<>()).add(karte);
        }
    }

    /**
     * Startet im Browser die Beobachtung einer Karte. Sobald die Karte sichtbar
     * wird, fordert der Browser über {@link #fordereNaechsteRundeAn()} die nächste Empfehlungsrunde an.
     * <p>
     * Dafür wird hier ein JavaScript {@code IntersectionObserver} verwendet. Dieser meldet, wenn ein Element
     * sichtbar wird, ohne dass bei jedem Scrollen zusätzlicher Code ausgeführt werden muss.
     *
     * @param karte Karte, bei deren Sichtbarwerden nachgeladen wird
     */
    private void beobachte(Empfehlungskarte karte) {
        nachladenErlaubt = true;
        // "$0" steht hier für den ersten übergebenen Parameter, also das Element dieser View.
        // Über "view.$server" können im Browser Methoden mit @ClientCallable
        // aufgerufen werden.
        String javaScriptMethode = "const view = $0;"
                + "new IntersectionObserver((eintraege, beobachter) => {"
                + "     if (eintraege[0].isIntersecting) {"
                + "         beobachter.disconnect();"    // Deaktivieren des Observers, damit die Karte nicht mehrere Empfehlungsrunden generiert
                + "         view.$server.fordereNaechsteRundeAn();" // Browser führt die Methode auf dem Server aus
                + "     }"
                + "}).observe(this);";
        karte.getElement().executeJs(javaScriptMethode, getElement());
    }

    /**
     * Wird vom Browser aufgerufen, wenn die beobachtete Karte sichtbar wird, und lädt die nächste Runde.
     */
    @ClientCallable
    private void fordereNaechsteRundeAn() {
        if (nachladenErlaubt) {
            nachladenErlaubt = false;
            ladeNaechsteRunde();
        }
    }

    /**
     * Speichert die Bewertung einer Empfehlung und überträgt sie auf alle Karten desselben Buches.
     * Schlägt das Speichern fehl, wird eine Fehlermeldung angezeigt und die Karten bleiben unverändert.
     *
     * @param empfehlungsdaten bewertete Empfehlung
     * @param feedback         neues Feedback
     */
    private void feedbackErhalten(EmpfehlungDto empfehlungsdaten, Feedback feedback) {
        try {
            empfehlungService.speichereFeedback(empfehlungsdaten.empfehlungId(), feedback, benutzer.get());
        } catch (RuntimeException e) {
            zeigeFehler("Deine Bewertung konnte nicht gespeichert werden.", e);
            return; // Abbruch der Methode
        }
        for (Empfehlungskarte karte : kartenZuBuch.get(empfehlungsdaten.buchId())) {
            karte.setzeFeedback(feedback);
        }
    }

    /**
     * Speichert ein Buch in der Bibliothek oder entfernt es wieder und überträgt den Status auf alle
     * Karten desselben Buches.
     * Schlägt das Speichern fehl, wird eine Fehlermeldung angezeigt und die Karten bleiben unverändert.
     *
     * @param empfehlungsdaten Empfehlung, deren Buch gespeichert oder entfernt wird
     * @param istGespeichert   {@code true}, wenn das Buch gespeichert werden soll
     */
    private void speichernKlickErhalten(EmpfehlungDto empfehlungsdaten, boolean istGespeichert) {
        try {
            if (istGespeichert) {
                empfehlungService.speichereInBibliothek(benutzer.get(), empfehlungsdaten.buchId());
            } else {
                empfehlungService.entferneAusBibliothek(benutzer.get(), empfehlungsdaten.buchId());
            }
        } catch (RuntimeException e) {
            zeigeFehler("Deine Bibliothek konnte nicht aktualisiert werden.", e);
            return; // Abbruch der Methode
        }
        for (Empfehlungskarte karte : kartenZuBuch.get(empfehlungsdaten.buchId())) {
            karte.setzeGespeichert(istGespeichert);
        }
    }

    /**
     * Öffnet den Dialog zum Ändern der Lieblingsgenres. Die bisherige Auswahl ist vorausgewählt,
     * und die neue Auswahl wirkt ab der nächsten Empfehlungsrunde.
     */
    private void oeffneLieblingsgenreAenderung() {
        Dialog genreDialog = new Dialog();
        List<GenreAuswahlDto> alleGenres;
        Set<Long> ausgewaehlteGenres;
        try {
            alleGenres = lieblingsgenreService.alleGenres();
            ausgewaehlteGenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get());
        } catch (RuntimeException e) {
            zeigeFehler("Deine Lieblingsgenres konnten nicht geladen werden.", e);
            return; // Fenster wird nicht geöffnet
        }
        String kopfZeileText = "Lieblingsgenres ändern";
        String ueberschriftText = "Was liest du gerne?";
        String beschreibungText = "Wähle mindestens ein Genre. Daraus entstehen deine Empfehlungen. Mit jeder Bewertung"
                + " werden die Empfehlungen für dich genauer.";
        String hinweisText = "Du kannst die Auswahl jederzeit ändern. Sie wirkt ab den nächsten Empfehlungen.";
        String buttonText = "Speichern";
        LieblingsgenreKarte lieblingsgenreKarte = new LieblingsgenreKarte(
                alleGenres,
                ausgewaehlteGenres,
                kopfZeileText,
                ueberschriftText,
                beschreibungText,
                hinweisText,
                buttonText,
                auswahl -> {
                    try {
                        lieblingsgenreService.speichereLieblingsgenres(benutzer.get(), auswahl);
                    } catch (RuntimeException e) {
                        zeigeFehler("Deine Lieblingsgenres konnten nicht gespeichert werden.", e);
                        return; // Fenster bleibt weiterhin geöffnet
                    }
                    genreDialog.close();
                });
        genreDialog.add(lieblingsgenreKarte);
        genreDialog.open();
    }

    /**
     * Öffnet den Dialog zur ersten Auswahl der Lieblingsgenres. Der Dialog lässt sich nicht schließen,
     * ohne eine Auswahl zu speichern, da ohne Lieblingsgenres keine passenden Empfehlungen erzeugt werden können.
     * Nach dem Speichern werden die Empfehlungen angezeigt.
     */
    private void oeffneLieblingsgenreOnboarding() {
        Dialog genreDialog = new Dialog();
        List<GenreAuswahlDto> alleGenres = lieblingsgenreService.alleGenres();
        Set<Long> ausgewaehlteGenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get());
        String kopfZeileText = "Lieblingsgenres auswählen";
        String ueberschriftText = "Was liest du gerne?";
        String beschreibungText = "Wähle mindestens ein Genre. Daraus entstehen deine Empfehlungen. Mit jeder Bewertung"
                + " werden die Empfehlungen für dich genauer.";
        String hinweisText = "Du kannst die Auswahl jederzeit ändern. Sie wirkt ab den nächsten Empfehlungen.";
        String buttonText = "Los geht's";
        LieblingsgenreKarte lieblingsgenreKarte = new LieblingsgenreKarte(
                alleGenres,
                ausgewaehlteGenres,
                kopfZeileText,
                ueberschriftText,
                beschreibungText,
                hinweisText,
                buttonText,
                auswahl -> {
                    try {
                        lieblingsgenreService.speichereLieblingsgenres(benutzer.get(), auswahl);
                    } catch (RuntimeException e) {
                        zeigeFehler("Deine Lieblingsgenres konnten nicht gespeichert werden.", e);
                        return; // Fenster bleibt geöffnet
                    }
                    genreDialog.close();
                    zeigeEmpfehlungen();
                });
        // Ohne Lieblingsgenres können keine passenden Empfehlungen erzeugt werden
        genreDialog.setCloseOnEsc(false);
        genreDialog.setCloseOnOutsideClick(false);
        genreDialog.add(lieblingsgenreKarte);
        genreDialog.open();
    }

    /**
     * Öffnet einen Bestätigungsdialog, bevor der Verlauf zurückgesetzt wird.
     */
    private void oeffneVerlaufZuruecksetzen() {
        Dialog dialog = new Dialog();
        H2 ueberschrift = new H2("Verlauf zurücksetzen?");
        ueberschrift.addClassName("bestaetigung-ueberschrift");

        Paragraph text = new Paragraph("Alle bisherigen Empfehlungen und deine Bewertungen "
                + "werden gelöscht. Deine Lieblingsgenres bleiben erhalten.");
        text.addClassName("bestaetigung-text");

        Button abbrechen = new Button("Abbrechen", e -> dialog.close());
        abbrechen.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Button zuruecksetzen = new Button("Zurücksetzen", e -> {
            dialog.close();
            verlaufZuruecksetzen();
        });
        zuruecksetzen.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Div buttonLeiste = new Div(abbrechen, zuruecksetzen);
        buttonLeiste.addClassName("bestaetigung-buttons");

        Div inhalt = new Div(ueberschrift, text, new Hr(), buttonLeiste);
        inhalt.addClassName("bestaetigung-inhalt");
        dialog.add(inhalt);
        dialog.open();
    }

    /**
     * Löscht den Verlauf, entfernt alle angezeigten Karten und erzeugt eine neue erste Runde.
     * Schlägt das Löschen fehl, bleiben die angezeigten Karten erhalten.
     */
    private void verlaufZuruecksetzen() {
        try {
            empfehlungService.setzeVerlaufZurueck(benutzer.get());
        } catch (RuntimeException e) {
            zeigeFehler("Der Verlauf konnte nicht zurückgesetzt werden.", e);
            return; // Abbruch der Methode
        }
        kartenbereich.removeAll();
        kartenZuBuch.clear();
        zeigeEmpfehlungen();
        // Zurückscrollen zur ersten Position in der neuen Runde nach dem Zurücksetzen des Verlaufs
        kartenbereich.getElement().executeJs("this.scrollTo({top: 0, behavior: 'instant'})");
    }

    /**
     * Steuert das Scrollen durch die Karten über Pfeil-Buttons als Alternative zum Mausrad oder auch Touchpad.
     * <p>
     * Das Scrollen läuft komplett im Browser ab, ohne Anfrage an den Server. Dadurch reagieren die Pfeile
     * sofort, auch wenn der Server gerade die nächste Empfehlungsrunde lädt.
     *
     * @param button   Navigationsbutton
     * @param richtung {@code -1} für nach oben, {@code 1} für nach unten
     */
    private void scrolltBeiKlick(Button button, int richtung) {
        // "this" ist der Button, "$0" der Kartenbereich und "$1" die Richtung. Da jede Karte genau so hoch ist
        // wie der gesamte sichtbare Kartenbereich (clientHeight), wird pro Klick genau eine Karte weitergescrollt.
        // Dies gilt nicht für Ansichten mit schmalen Bilschirmbreiten. Hier sind die Pfeil-Buttons ausgeblendet.
        String javaScriptMethode = "this.addEventListener('click', () => "
                + "$0.scrollBy({top: $1 * $0.clientHeight, behavior: 'smooth'}))";
        button.getElement().executeJs(javaScriptMethode, kartenbereich.getElement(), richtung);
    }

    /**
     * Protokolliert einen Fehler und zeigt dem Benutzer eine Fehlermeldung an, statt die Seite mit einer
     * technischen Fehlermeldung abbrechen zu lassen.
     *
     * @param text   Meldung für den Benutzer
     * @param fehler aufgetretener Fehler
     */
    private void zeigeFehler(String text, RuntimeException fehler) {
        LOG.warn(text, fehler);
        Notification meldung = Notification.show(text, 4000, Notification.Position.BOTTOM_CENTER);
        meldung.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
