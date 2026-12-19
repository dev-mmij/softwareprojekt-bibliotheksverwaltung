package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungsparameterDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungsparameterService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H4;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.slider.DecimalSlider;
import com.vaadin.flow.component.textfield.NumberField;
import com.vaadin.flow.router.Menu;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.RolesAllowed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;


/**
 * Admin-Ansicht zum Einstellen der Empfehlungsparameter. Jeder Parameter wird mit Beschreibung,
 * Slider und Zahlenfeld angezeigt.
 * <p>
 * Nur für Benutzer mit der Rolle {@code ADMIN} erreichbar.
 *
 * @author Niklas Prell
 */
@PageTitle("Empfehlungsparameter")
@Route("admin/empfehlungsparameter")
@Menu(order = 900, icon = LineAwesomeIconUrl.SLIDERS_H_SOLID)
@RolesAllowed("ADMIN")
@StyleSheet("styles/empfehlung/empfehlungsparameter.css")
public class EmpfehlungsparameterView extends VerticalLayout {

    /**
     * Art der Statusmeldung, die Icon und die Farbe des Statusbalkens bestimmt.
     */
    private enum Statusart {ERFOLG, FEHLER, HINWEIS}

    /**
     * Protokolliert Fehler, die beim Laden oder Speichern auftreten.
     */
    private static final Logger LOG = LoggerFactory.getLogger(EmpfehlungsparameterView.class);

    private final EmpfehlungsparameterService empfehlungsparameterService;
    private final Div parameterListe;
    private final Map<EmpfehlungsparameterDto, DecimalSlider> empfehlungsparameterFelder = new HashMap<>();
    private final Div statusBalken;

    /**
     * Erzeugt die Ansicht und lädt die aktuellen Parameter.
     *
     * @param empfehlungsparameterService Service zum Laden, Speichern und Zurücksetzen der Parameter
     */
    public EmpfehlungsparameterView(EmpfehlungsparameterService empfehlungsparameterService) {
        this.empfehlungsparameterService = empfehlungsparameterService;
        addClassName("empfehlungsparameter-view");
        setSizeFull();

        // Seitenüberschrift
        H2 ueberschrift = new H2("Empfehlungsparameter");
        ueberschrift.addClassName("seiten-titel");
        Paragraph seitenBeschreibung = new Paragraph("Lege fest, wie Readly Interessen gewichtet und neue Bücher empfiehlt.");
        seitenBeschreibung.addClassName("seiten-beschreibung");

        // Statusbalken
        statusBalken = new Div();
        statusBalken.setVisible(false);
        statusBalken.addClassName("statusmeldung");

        // Tabelle der Empfehlungsparameter
        parameterListe = new Div();
        parameterListe.addClassName("parameter-liste");
        ladeParameter();
        setFlexGrow(1.0, parameterListe);

        // Buttons zum Speichern und Zurücksetzen
        Button zuruecksetzButton = new Button("Zurücksetzen");
        zuruecksetzButton.addClickListener(e -> zuruecksetzen());
        Button speicherButton = new Button("Speichern");
        speicherButton.addClickListener(e -> speichern());
        speicherButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout buttonLeiste = new HorizontalLayout(statusBalken, zuruecksetzButton, speicherButton);
        buttonLeiste.addClassName("button-leiste");

        // Hinzufügen aller Elemente
        add(ueberschrift, seitenBeschreibung, parameterListe, buttonLeiste);
    }

    /**
     * Erzeugt die linke Zelle einer Parameterzeile mit der Kennung und darunter der Beschreibung.
     *
     * @param empfehlungsparameter anzuzeigender Parameter
     * @return Zelle mit Kennung und Beschreibung
     */
    private VerticalLayout parameterMitBeschreibung(EmpfehlungsparameterDto empfehlungsparameter) {
        H4 parameterKennung = new H4(empfehlungsparameter.definition().name());
        parameterKennung.addClassName("parameter-kennung");
        Paragraph parameterBeschreibung = new Paragraph(empfehlungsparameter.definition().getBeschreibung());
        parameterBeschreibung.addClassName("parameter-beschreibung");
        VerticalLayout zelle = new VerticalLayout(parameterKennung, parameterBeschreibung);
        zelle.setSpacing(false);
        zelle.addClassName("parameter-zelle");
        return zelle;
    }

    /**
     * Erzeugt die rechte Zelle einer Parameterzeile mit Schieberegler und Zahlenfeld. Beide sind
     * miteinander synchronisiert. Eine Änderung an einem Element wird in das andere übernommen. Eingaben im
     * Zahlenfeld werden auf den nächsten gültigen Wert gerundet und ein leeres Feld wird auf das Minimum gesetzt.
     *
     * @param empfehlungsparameter einzustellender Parameter
     * @return Zelle mit Schieberegler und Zahlenfeld
     */
    private HorizontalLayout wertEingabe(EmpfehlungsparameterDto empfehlungsparameter) {
        EmpfehlungsparameterDefinition parameterDefinition = empfehlungsparameter.definition();

        // Slider
        DecimalSlider slider = new DecimalSlider(parameterDefinition.getMinimum(), parameterDefinition.getMaximum());
        slider.setStep(parameterDefinition.getSchrittweite());
        slider.setValue(empfehlungsparameter.wert());
        slider.setMinMaxVisible(true);
        slider.addClassName("wert-slider");

        // Zahlenfeld
        NumberField feld = new NumberField();
        feld.setMin(parameterDefinition.getMinimum());
        feld.setMax(parameterDefinition.getMaximum());
        feld.setStep(parameterDefinition.getSchrittweite());
        feld.setValue(empfehlungsparameter.wert());
        feld.addClassName("parameter-feld");

        // Synchronisieren der beiden Elemente
        slider.addValueChangeListener(e -> {
            feld.setValue(e.getValue());
            aktualisiereAenderungsstatus();
        });
        feld.addValueChangeListener(e -> {
            if (e.getValue() == null) {
                feld.setValue(parameterDefinition.getMinimum());
            } else {
                double korrigierterWert = parameterDefinition.naechsterGueltigerWert(e.getValue());
                feld.setValue(korrigierterWert);
                slider.setValue(korrigierterWert);
            }
            aktualisiereAenderungsstatus();
        });

        // Slider wird zum Auslesen des aktuellen Wertes verwendet
        empfehlungsparameterFelder.put(empfehlungsparameter, slider);
        HorizontalLayout wertEingabe = new HorizontalLayout(slider, feld);
        wertEingabe.addClassName("wert-eingabe");
        return wertEingabe;
    }

    /**
     * Lädt alle Parameter neu aus der Datenbank und baut die Tabelle neu auf.
     */
    private void ladeParameter() {
        List<EmpfehlungsparameterDto> alleParameter;
        try {
            alleParameter = empfehlungsparameterService.getEmpfehlungsparameter();
        } catch (RuntimeException e) {
            zeigeFehler("Die Parameter konnten nicht geladen werden. Lade die Seite neu, um es erneut zu versuchen.", e);
            return; // Abbruch der Methode
        }
        parameterListe.removeAll();
        empfehlungsparameterFelder.clear();

        // Kopfzeile
        Span kopfParameter = new Span("Parameter & Beschreibung");
        kopfParameter.addClassName("parameter-zelle");
        Span kopfWert = new Span("Wert");
        kopfWert.addClassName("wert-eingabe");
        Div kopfzeile = new Div(kopfParameter, kopfWert);
        parameterListe.add(kopfzeile);

        // Parameterzeilen
        kopfzeile.addClassNames("parameter-zeile", "parameter-kopf");
        for (EmpfehlungsparameterDto parameter : alleParameter) {
            Div zeile = new Div(parameterMitBeschreibung(parameter), wertEingabe(parameter));
            zeile.addClassName("parameter-zeile");
            parameterListe.add(zeile);
        }
    }

    /**
     * Zeigt einen Hinweis an, wenn es ungespeicherte Änderungen gibt und blendet den Statusbalken sonst aus.
     */
    private void aktualisiereAenderungsstatus() {
        if (gibtUngespeicherteAenderungen()) {
            zeigeStatus(Statusart.HINWEIS, "Ungespeicherte Änderungen");
        } else {
            statusBalken.setVisible(false);
        }
    }

    /**
     * Zeigt eine passende Meldung im Statusbalken an
     *
     * @param status Art der Meldung
     * @param text   anzuzeigender Text
     */
    private void zeigeStatus(Statusart status, String text) {
        VaadinIcon statusIcon = switch (status) {
            case HINWEIS -> VaadinIcon.INFO_CIRCLE;
            case ERFOLG -> VaadinIcon.CHECK_CIRCLE;
            case FEHLER -> VaadinIcon.WARNING;
        };
        statusBalken.removeAll();
        statusBalken.add(new Icon(statusIcon), new Span(text));
        statusBalken.setClassName("status-hinweis", status == Statusart.HINWEIS);
        statusBalken.setClassName("status-erfolg", status == Statusart.ERFOLG);
        statusBalken.setClassName("status-fehler", status == Statusart.FEHLER);
        statusBalken.setVisible(true);
    }

    /**
     * Protokolliert einen unerwarteten Fehler und zeigt eine verständliche Meldung im Statusbalken an.
     *
     * @param text   Meldung für den Admin
     * @param fehler aufgetretener Fehler
     */
    private void zeigeFehler(String text, RuntimeException fehler) {
        LOG.warn(text, fehler);
        zeigeStatus(Statusart.FEHLER, text);
    }

    /**
     * Speichert die eingestellten Werte aller Parameter. Bei Erfolg wird die Tabelle neu geladen,
     * bei einem Fehler wird die Meldung im Statusbalken angezeigt.
     */
    private void speichern() {
        Map<EmpfehlungsparameterDefinition, Double> neueParameterWerte = new HashMap<>();
        empfehlungsparameterFelder.forEach((parameter, slider)
                -> neueParameterWerte.put(parameter.definition(), slider.getValue()));
        try {
            empfehlungsparameterService.speichern(neueParameterWerte);
            zeigeStatus(Statusart.ERFOLG, "Die Änderungen wurden erfolgreich gespeichert.");
            ladeParameter();
        } catch (IllegalArgumentException | NoSuchElementException e) {
            zeigeStatus(Statusart.FEHLER, e.getMessage());
        } catch (RuntimeException e) {
            zeigeFehler("Die Änderungen konnten nicht gespeichert werden.", e);
        }
    }

    /**
     * Setzt alle Parameter auf ihre Standardwerte zurück und lädt die Tabelle neu.
     */
    private void zuruecksetzen() {
        try {
            empfehlungsparameterService.zuruecksetzen();
            zeigeStatus(Statusart.ERFOLG, "Die Empfehlungsparameter wurden erfolgreich zurückgesetzt.");
            ladeParameter();
        } catch (IllegalArgumentException e) {
            zeigeStatus(Statusart.FEHLER, e.getMessage());
        } catch (RuntimeException e) {
            zeigeFehler("Die Parameter konnten nicht zurückgesetzt werden.", e);
        }
    }

    /**
     * Prüft, ob mindestens ein Slider einen anderen Wert hat als den in der Datenbank gespeicherten Wert.
     *
     * @return {@code true}, wenn es ungespeicherte Änderungen gibt
     */
    private boolean gibtUngespeicherteAenderungen() {
        for (Map.Entry<EmpfehlungsparameterDto, DecimalSlider> eintrag : empfehlungsparameterFelder.entrySet()) {
            if (eintrag.getKey().wert() != eintrag.getValue().getValue()) {
                return true;
            }
        }
        return false;
    }
}
