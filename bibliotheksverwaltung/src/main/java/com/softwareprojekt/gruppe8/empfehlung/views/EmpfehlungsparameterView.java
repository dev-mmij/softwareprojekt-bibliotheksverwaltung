package com.softwareprojekt.gruppe8.empfehlung.views;

import com.softwareprojekt.gruppe8.empfehlung.dto.EmpfehlungsparameterDto;
import com.softwareprojekt.gruppe8.empfehlung.entity.EmpfehlungsparameterDefinition;
import com.softwareprojekt.gruppe8.empfehlung.service.EmpfehlungsparameterService;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.*;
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
import org.vaadin.lineawesome.LineAwesomeIconUrl;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;


/**
 * Admin-Ansicht zum Einstellen der Empfehlungsparameter
 *
 * @author Niklas Prell
 */

@PageTitle("Empfehlungsparameter")
@Route("admin/empfehlungsparameter")
@Menu(order = 900, icon = LineAwesomeIconUrl.SLIDERS_H_SOLID)
@RolesAllowed("ADMIN")
@StyleSheet("styles/empfehlung/empfehlungsparameter.css")

public class EmpfehlungsparameterView extends VerticalLayout {

    private final EmpfehlungsparameterService empfehlungsparameterService;
    private final Div parameterListe;
    private final Map<EmpfehlungsparameterDto, DecimalSlider> empfehlungsparameterFelder = new HashMap<>();
    private final Div statusBalken;


    private enum Statusart {ERFOLG, FEHLER, HINWEIS}

    public EmpfehlungsparameterView(EmpfehlungsparameterService empfehlungsparameterService) {

        this.empfehlungsparameterService = empfehlungsparameterService;
        addClassName("empfehlungsparameter-view");
        setSizeFull();

        //Ueberschrift
        H2 ueberschrift = new H2("Empfehlungsparameter");
        ueberschrift.addClassName("seiten-titel");
        Paragraph seitenBeschreibung = new Paragraph("Lege fest, wie Readly Interessen gewichtet und neue Bücher empfiehlt.");
        seitenBeschreibung.addClassName("seiten-beschreibung");

        //Statusbalken
        statusBalken = new Div();
        statusBalken.setVisible(false);
        statusBalken.addClassName("statusmeldung");

        //Tabelle der Empfehlungsparameter
        parameterListe = new Div();
        ladeParameter();
        setFlexGrow(1.0, parameterListe);

        //Button zum Speichern und Zuruecksetzen
        Button zuruecksetzButton = new Button("Zurücksetzen");
        zuruecksetzButton.addClickListener(e -> zuruecksetzen());
        Button speicherButton = new Button("Speichern");
        speicherButton.addClickListener(e -> speichern());
        speicherButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        HorizontalLayout buttonLeiste = new HorizontalLayout(statusBalken, zuruecksetzButton, speicherButton);
        buttonLeiste.addClassName("button-leiste");


        //Hinzufuegen aller Elemente
        add(ueberschrift, seitenBeschreibung, parameterListe, buttonLeiste);
    }

    /**
     * Liefert ein VerticalLayout mit der Kennung eines Empfehlungsparameters mit der Beschreibung unten
     * drunter.
     *
     * @param empfehlungsparameter
     * @return VerticalLayout mit Kennung und Beschreibung eines Empfehlungsparameters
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
     * Liefert ein HorizontalLayout mit den Werten eines Parameters als Slider und Feld.
     *
     * @param empfehlungsparameter
     * @return HorizontalLayout mit DecimalSlider und NumberField zum Einstellen eines Empfehlungsparameters.
     */
    private HorizontalLayout wertEingabe(EmpfehlungsparameterDto empfehlungsparameter) {
        EmpfehlungsparameterDefinition parameterDefinition = empfehlungsparameter.definition();
        //Slider
        DecimalSlider slider = new DecimalSlider(parameterDefinition.getMinimum(), parameterDefinition.getMaximum());
        slider.setStep(parameterDefinition.getSchrittweite());
        slider.setValue(empfehlungsparameter.wert());
        slider.setMinMaxVisible(true);
        slider.addClassName("wert-slider");

        //Nummernfeld
        NumberField feld = new NumberField();
        feld.setMin(parameterDefinition.getMinimum());
        feld.setMax(parameterDefinition.getMaximum());
        feld.setStep(parameterDefinition.getSchrittweite());
        feld.setValue(empfehlungsparameter.wert());
        feld.addClassName("parameter-feld");

        //Synchronisieren der beiden Elemente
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
        empfehlungsparameterFelder.put(empfehlungsparameter, slider);
        HorizontalLayout wertEingabe = new HorizontalLayout(slider, feld);
        wertEingabe.addClassName("wert-eingabe");
        return wertEingabe;
    }

    private void ladeParameter() {
        parameterListe.removeAll();
        empfehlungsparameterFelder.clear();

        //Kopfzeile
        Span kopfParameter = new Span("Parameter & Beschreibung");
        kopfParameter.addClassName("parameter-zelle");
        Span kopfWert = new Span("Wert");
        kopfWert.addClassName("wert-eingabe");
        Div kopfzeile = new Div(kopfParameter, kopfWert);
        parameterListe.add(kopfzeile);

        //Parameterzeilen
        kopfzeile.addClassNames("parameter-zeile", "parameter-kopf");
        for(EmpfehlungsparameterDto parameter : empfehlungsparameterService.getEmpfehlungsparameter()){
            Div zeile = new Div(parameterMitBeschreibung(parameter), wertEingabe(parameter));
            zeile.addClassName("parameter-zeile");
            parameterListe.add(zeile);
        }
        parameterListe.addClassNames("parameter-liste");
    }

    private void aktualisiereAenderungsstatus() {
        if (gibtUngespeicherteAenderungen()) {
            zeigeStatus(Statusart.HINWEIS, "Ungespeicherte Änderungen");
        } else {
            statusBalken.setVisible(false);
        }
    }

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
        }
    }

    private void zuruecksetzen() {
        try {
            empfehlungsparameterService.zuruecksetzen();
            zeigeStatus(Statusart.ERFOLG, "Die Empfehlungsparameter wurden erfolgreich zurückgesetzt.");
           ladeParameter();
        } catch (IllegalArgumentException e) {
            zeigeStatus(Statusart.FEHLER, e.getMessage());
        }
    }

    private boolean gibtUngespeicherteAenderungen() {
        for (Map.Entry<EmpfehlungsparameterDto, DecimalSlider> eintrag : empfehlungsparameterFelder.entrySet()) {
            if (eintrag.getKey().wert() != eintrag.getValue().getValue()) {
                return true;
            }
        }
        return false;
    }
}
