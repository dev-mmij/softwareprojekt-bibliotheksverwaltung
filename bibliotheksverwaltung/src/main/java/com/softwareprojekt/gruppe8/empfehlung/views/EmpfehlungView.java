package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.domain.Feedback;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungService;
import com.softwareprojekt.gruppe8.empfehlung.service.Empfehlungsdaten;
import com.softwareprojekt.gruppe8.empfehlung.service.GenreAuswahl;
import com.softwareprojekt.gruppe8.empfehlung.service.LieblingsgenreService;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.ClientCallable;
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
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import jakarta.annotation.security.PermitAll;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.*;

/**
 * View zum Anzeigen der Empfehlungen (Fuer-Dich)
 *
 * @author Niklas Prell
 */

@PageTitle("Für Dich")
@Route("fuer-dich")
@RouteAlias("")
@Menu(order = 0, icon = LineAwesomeIconUrl.STAR)
@PermitAll
@StyleSheet("styles/empfehlung/empfehlung.css")
public class EmpfehlungView extends VerticalLayout {

    private static final int NEULADE_POSITION_VOR_ENDE = 2;
    private final EmpfehlungService empfehlungService;
    private final LieblingsgenreService lieblingsgenreService;
    private final Optional<User> benutzer;
    private Div kartenbereich;
    private final Map<Long, List<Empfehlungskarte>> kartenZuBuch = new HashMap<>();
    private boolean nachladenErlaubt;

    public EmpfehlungView(EmpfehlungService empfehlungService, LieblingsgenreService lieblingsgenreService, AuthenticatedUser authenticatedUser) {
        this.empfehlungService = empfehlungService;
        this.lieblingsgenreService = lieblingsgenreService;
        benutzer = authenticatedUser.get();
        nachladenErlaubt = false;
        setSizeFull();
        addClassName("empfehlung-view");

        if (benutzer.isPresent()) {
            //Ueberschrift
            H2 ueberschrift = new H2("Für dich");
            ueberschrift.addClassName("seiten-titel");

            Paragraph seitenBeschreibung = new Paragraph("Entdecke Bücher, die dir gefallen könnten!");
            seitenBeschreibung.addClassName("seiten-beschreibung");

            Div seitenkopfText = new Div(ueberschrift, seitenBeschreibung);

            Button lieblingsgenresAendern = new Button("Lieblingsgenres ändern", new Icon(VaadinIcon.SLIDERS));
            lieblingsgenresAendern.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            lieblingsgenresAendern.addClickListener(e -> oeffneLieblingsgenreAenderung());

            Button verlaufZuruecksetzen = new Button(new Icon(VaadinIcon.TIME_BACKWARD));
            verlaufZuruecksetzen.setTooltipText("Verlauf zurücksetzen");
            verlaufZuruecksetzen.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            verlaufZuruecksetzen.addClickListener(e -> oeffneVerlaufZuruecksetzen());

            Div seitenkopfButtons = new Div(lieblingsgenresAendern,  verlaufZuruecksetzen);
            seitenkopfButtons.addClassName("seitenkopf-buttons");

            Div seitenkopf = new Div(seitenkopfText, seitenkopfButtons);
            seitenkopf.addClassName("seitenkopf");

            //Karten
            kartenbereich = new Div();
            kartenbereich.addClassName("kartenbereich");

            //Navigationsbutton
            Button scrollNachOben = new Button(new Icon(VaadinIcon.CHEVRON_UP));
            scrollNachOben.addThemeVariants(ButtonVariant.LUMO_ICON);
            scrollNachOben.addClassName("navigation-button");
            scrollNachOben.setTooltipText("Vorheriges Buch");
            scrolltBeiKlick(scrollNachOben, -1);

            Button scrollNachUnten = new Button(new Icon(VaadinIcon.CHEVRON_DOWN));
            scrollNachUnten.addThemeVariants(ButtonVariant.LUMO_ICON);
            scrollNachUnten.addClassName("navigation-button");
            scrollNachUnten.setTooltipText("Nächstes Buch");
            scrolltBeiKlick(scrollNachUnten, 1);

            Div navigationsleiste = new Div(scrollNachOben, scrollNachUnten);
            navigationsleiste.addClassName("navigationsleiste");

            //Inhaltsbereich
            Div inhalt = new Div(kartenbereich, navigationsleiste);
            inhalt.addClassName("inhalt");

            //Hinzufuegen aller Elemente
            add(seitenkopf, inhalt);
            setFlexGrow(1, inhalt);

            if (lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get()).isEmpty()) {
                oeffneLieblingsgenreOnboarding();
            } else {
                zeigeEmpfehlungen();
            }
        } else {
            add(new Paragraph("Bitte melde dich an, um Empfehlungen zu sehen."));
        }
    }


    private void ladeNaechsteRunde() {
        List<Empfehlungsdaten> empfehlungen = empfehlungService.erzeugeNaechsteEmpfehlungsrunde(benutzer.get());
        if (!empfehlungen.isEmpty()) {
            zeigeKarten(empfehlungen);
        } else {
            String anzeigeText = kartenbereich.getComponentCount() == 0 ? "Aktuell gibt es keine Empfehlungen für dich." : "Keine weiteren Empfehlungen verfügbar.";
            Paragraph hinweis = new Paragraph(anzeigeText);
            hinweis.addClassName("empfehlungen-hinweis");
            kartenbereich.add(hinweis);
        }
    }

    @ClientCallable
    private void fordereNaechsteRundeAn() {
        if(nachladenErlaubt) {
            nachladenErlaubt = false;
            ladeNaechsteRunde();
        }
    }

    private void beobachte(Empfehlungskarte karte) {
        nachladenErlaubt = true;
        String javaScriptMethode = "const view = $0;" //Speichern der als Parameter uebergebenen EmpfehlungView (festgelegeter Name)
                + "new IntersectionObserver((eintraege, beobachter) => {"
                + "if (eintraege[0].isIntersecting) {"
                + "beobachter.disconnect();"    //Deaktivieren des Observers, damit nicht jede Karte eine neue Empfehlungsrunde generiert
                + "view.$server.fordereNaechsteRundeAn();"
                + "}"
                + "}).observe(this);";
        karte.getElement().executeJs(javaScriptMethode, getElement());
    }

    private void feedbackErhalten(Empfehlungsdaten empfehlungsdaten, Feedback feedback) {
        empfehlungService.speichereFeedback(empfehlungsdaten.getEmpfehlungId(), feedback, benutzer.get());
        for (Empfehlungskarte karte : kartenZuBuch.get(empfehlungsdaten.getBuchId())) {
            karte.setzeFeedback(feedback);
        }
    }

    private void speichernKlickErhalten(Empfehlungsdaten daten, boolean istGespeichert) {
        if (istGespeichert) {
            empfehlungService.speichereInBibliothek(benutzer.get(), daten.getBuchId());
        } else {
            empfehlungService.entferneAusBibliothek(benutzer.get(), daten.getBuchId());
        }
        kartenZuBuch.get(daten.getBuchId()).forEach(karte -> karte.setzeGespeichert(istGespeichert));
    }

    private void zeigeKarten(List<Empfehlungsdaten> empfehlungen) {
        for (int i = 0; i < empfehlungen.size(); i++) {
            Empfehlungsdaten aktuelleEmpfehlung = empfehlungen.get(i);
            Empfehlungskarte karte = new Empfehlungskarte(
                    aktuelleEmpfehlung,
                    feedback -> feedbackErhalten(aktuelleEmpfehlung, feedback),
                    istGespeichert -> speichernKlickErhalten(aktuelleEmpfehlung, istGespeichert));
            if (i == Math.max(0, empfehlungen.size() - NEULADE_POSITION_VOR_ENDE)) { //Neuladen der naechsten Empfehlungen ab dieser Karte
                beobachte(karte);
            }
            kartenbereich.add(karte);
            kartenZuBuch.computeIfAbsent(aktuelleEmpfehlung.getBuchId(), id -> new ArrayList<>()).add(karte); //Fuegt die Karte der Map hinzu. Existiert die Liste als Value noch nicht wird diese erzeugt.
        }
    }

    private void oeffneLieblingsgenreAenderung() {
        Dialog genreDialog = new Dialog();
        List<GenreAuswahl> alleGenres = lieblingsgenreService.alleGenres();
        Set<Long> ausgewaehlteGenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get());
        String kopfZeileText = "Lieblingsgenre ändern";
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
                    lieblingsgenreService.speichereLieblingsgenres(benutzer.get(), auswahl);
                    genreDialog.close();
                });
        lieblingsgenreKarte.addClassName("im-dialog");
        genreDialog.add(lieblingsgenreKarte);
        genreDialog.open();
    }

    private void oeffneLieblingsgenreOnboarding() {
        Dialog genreDialog = new Dialog();
        List<GenreAuswahl> alleGenres = lieblingsgenreService.alleGenres();
        Set<Long> ausgewaehlteGenres = lieblingsgenreService.ladeLieblingsgenreIds(benutzer.get());
        String kopfZeileText = "Lieblingsgenre auswählen";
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
                    lieblingsgenreService.speichereLieblingsgenres(benutzer.get(), auswahl);
                    genreDialog.close();
                    zeigeEmpfehlungen();
                });
        lieblingsgenreKarte.addClassName("im-dialog");
        genreDialog.setCloseOnEsc(false);
        genreDialog.setCloseOnOutsideClick(false);
        genreDialog.add(lieblingsgenreKarte);
        genreDialog.open();
    }

    private void zeigeEmpfehlungen() {
        List<Empfehlungsdaten> letzteEmpfehlungen = empfehlungService.ladeLetzteEmpfehlungen(benutzer.get());
        if (letzteEmpfehlungen.isEmpty()) {
            ladeNaechsteRunde();
        } else {
            zeigeKarten(letzteEmpfehlungen);
        }
    }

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

    private void verlaufZuruecksetzen() {
        empfehlungService.setzeVerlaufZurueck(benutzer.get());
        kartenbereich.removeAll();
        kartenZuBuch.clear();
        zeigeEmpfehlungen();
    }

    private void scrolltBeiKlick(Button button, int richtung) {
        String javaScriptMethode = "this.addEventListener('click', () => "
            + "$0.scrollBy({top: $1 * $0.clientHeight, behavior: 'smooth'}))"; //ClientHeight entspricht der Höhe einer Karte
        button.getElement().executeJs(javaScriptMethode, kartenbereich.getElement(), richtung);
    }
}
