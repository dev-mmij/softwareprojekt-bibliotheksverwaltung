//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.views;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.component.orderedlayout.FlexComponent.Alignment;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.tabs.Tabs;

// Gemeinsame UI-Bausteine ohne Fachlogik oder Benutzerzustand.
final class ReadlyUi {
    private ReadlyUi() {}

    // Erstellt eine Karte; Kalenderkarten behalten ihre automatische Breite.
    static Div erstelleKarte(String cssKlasse, boolean volleBreite) {
        Div karte = new Div();
        if (volleBreite) karte.setWidthFull();
        karte.addClassName(cssKlasse);
        return karte;
    }

    // Erstellt den zentrierten, responsiven Seitencontainer.
    static VerticalLayout erstelleSeitenContainer(VerticalLayout view, String praefix) {
        view.setWidthFull();
        view.setPadding(false);
        view.setSpacing(false);
        view.addClassName(praefix + "-view");
        VerticalLayout container = new VerticalLayout();
        container.setWidthFull();
        container.setPadding(true);
        container.setSpacing(true);
        container.addClassName(praefix + "-seitencontainer");
        view.add(container);
        return container;
    }

    // Ordnet Kennzahlen bei wenig Platz automatisch untereinander an.
    static void konfiguriereKennzahlen(HorizontalLayout zeile, String praefix) {
        zeile.setWidthFull();
        zeile.addClassName(praefix + "-kennzahlen");
        zeile.getChildren().forEach(komponente -> komponente.getElement().getClassList().add(praefix + "-kennzahlen-kind"));
    }

    // Platziert die Aktualisierung rechts neben der Navigation.
    static HorizontalLayout erstelleWerkzeugleiste(Tabs navigation, Runnable neuLaden) {
        Button aktualisieren = new Button("Aktualisieren", event -> neuLaden.run());
        aktualisieren.addClassName("challenge-aktualisieren");
        navigation.setWidth(null);
        navigation.addClassName("challenge-navigation");
        HorizontalLayout zeile = new HorizontalLayout(navigation, aktualisieren);
        zeile.setWidthFull();
        zeile.setAlignItems(Alignment.CENTER);
        zeile.addClassName("challenge-zeile");
        return zeile;
    }

    // Zeigt eine grüne Erfolgsmeldung an.
    static void zeigeErfolg(String nachricht) {
        Notification.show(nachricht).addThemeVariants(NotificationVariant.LUMO_SUCCESS);
    }

    // Zeigt eine rote Fehlermeldung an.
    static void zeigeFehler(String nachricht) {
        Notification.show(nachricht == null ? "Ein Fehler ist aufgetreten." : nachricht).addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
}
