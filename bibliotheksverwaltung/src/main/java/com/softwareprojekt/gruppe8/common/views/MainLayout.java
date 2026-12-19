package com.softwareprojekt.gruppe8.common.views;

import com.softwareprojekt.gruppe8.common.ProfilbildUtil;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.applayout.AppLayout;
import com.vaadin.flow.component.applayout.DrawerToggle;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.contextmenu.MenuItem;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.Icon;
import com.vaadin.flow.component.icon.SvgIcon;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.menubar.MenuBar;
import com.vaadin.flow.component.orderedlayout.Scroller;
import com.vaadin.flow.component.sidenav.SideNav;
import com.vaadin.flow.component.sidenav.SideNavItem;
import com.vaadin.flow.router.Layout;
import com.vaadin.flow.server.auth.AnonymousAllowed;
import com.vaadin.flow.server.menu.MenuConfiguration;
import com.vaadin.flow.server.menu.MenuEntry;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;

/**
 * Hauptlayout der Anwendung mit oberer Leiste (Logo, Einstellungen, Benutzermenü) und Seitenleiste.
 * <p>
 * Grundlage ist das von Vaadin generierte Layout.
 *
 * @author Niklas Prell
 * @author Fabian Brandt
 */
@Layout
@AnonymousAllowed
@StyleSheet("styles/styles.css")
public class MainLayout extends AppLayout {

    /**
     * Kleinster {@code @Menu}-order-Wert für Seiten im Bereich "Lesen"
     */
    private static final int ORDER_LESEN = 200;
    /**
     * Kleinster {@code @Menu}-order-Wert für Seiten im Bereich "Handel"
     */
    private static final int ORDER_HANDEL = 300;
    /**
     * Kleinster {@code @Menu}-order-Wert für Seiten im Bereich "Mein Konto"
     */
    private static final int ORDER_KONTO = 500;
    /**
     * Kleinster {@code @Menu}-order-Wert für Seiten im Bereich "Administration"
     */
    private static final int ORDER_ADMINISTRATION = 900;

    private final AuthenticatedUser authenticatedUser;
    private Avatar benutzerAvatar;
    private Span benutzerNameSpan;

    /**
     * Erzeugt das Layout mit Seitenleiste und oberer Leiste.
     *
     * @param authenticatedUser liefert den angemeldeten Benutzer für das Benutzermenü
     */
    public MainLayout(AuthenticatedUser authenticatedUser) {
        this.authenticatedUser = authenticatedUser;

        // Obere Leiste über die volle Breite, Seitenleiste darunter
        setPrimarySection(Section.NAVBAR);
        fuelleSeitenleiste();
        fuelleKopfleiste();
        addClassName("readly-layout");
    }

    /**
     * Aktualisiert das Profilbild im Benutzermenü.
     * Diese Methode kann nach einem erfolgreichen Profilbild-Upload aufgerufen werden.
     *
     * @param profilbild  Bilddaten
     * @param contentType Bildformat
     */
    public void aktualisiereProfilbild(byte[] profilbild, String contentType) {
        if (benutzerAvatar == null || profilbild == null || profilbild.length == 0) {
            return;
        }

        String typ = contentType == null || contentType.isBlank()
                ? "image/jpeg"
                : contentType;

        DownloadHandler imageHandler = DownloadHandler.fromInputStream(
                event -> new DownloadResponse(
                        new ByteArrayInputStream(profilbild),
                        "profile-pic",
                        typ,
                        profilbild.length
                )
        );

        benutzerAvatar.setImageHandler(imageHandler);
    }

    /**
     * Aktualisiert den Anzeigenamen im Benutzermenü. Ist kein Benutzer angemeldet, passiert nichts.
     *
     * @param anzeigename neuer Anzeigename
     */
    public void aktualisiereAnzeigename(String anzeigename) {
        if (benutzerNameSpan != null) {
            benutzerNameSpan.setText(anzeigename);
        }
    }

    /**
     * Aktualisiert das Benutzermenü nach einer Änderung am Profil: Anzeigename,
     * Initialen des Avatars und Profilbild.
     *
     * @param benutzer Benutzer mit dem aktuellen Profil
     */
    public void aktualisiereBenutzer(User benutzer) {
        if (benutzer == null || benutzer.getProfil() == null) {
            return;
        }

        Profil profil = benutzer.getProfil();

        aktualisiereAnzeigename(profilAnzeigename(benutzer));

        if (benutzerAvatar != null) {
            benutzerAvatar.setAbbreviation(ProfilbildUtil.erstelleKuerzel(
                    profil.getVorname(),
                    profil.getNachname()
            ));
        }

        aktualisiereProfilbild(profil.getProfilbild(), null);
    }

    /**
     * Fügt den Button zum Ein- und Ausklappen der Seitenleiste, das Logo und das Benutzermenü
     * in die obere Leiste ein.
     */
    private void fuelleKopfleiste() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Navigation ein- und ausklappen");

        addToNavbar(toggle, erstelleLogo(), erstelleBenutzermenue());
    }

    /**
     * Fügt die Navigation in die Seitenleiste ein. Der Scroller sorgt dafür, dass sie bei vielen
     * Einträgen scrollbar bleibt.
     */
    private void fuelleSeitenleiste() {
        addToDrawer(new Scroller(erstelleNavigation()));
    }

    /**
     * Baut die Seitenleiste aus allen Seiten mit {@code @Menu}-Annotation. Der Administrationsbereich
     * wird nur angezeigt, wenn der Benutzer mindestens eine Admin-Seite sehen darf.
     *
     * @return Navigation mit allen Bereichen
     */
    private Div erstelleNavigation() {
        Div nav = new Div();
        nav.addClassName("navigation");

        SideNav entdeckenNav = erstelleNavigationsbereich("Entdecken");
        SideNav lesenNav = erstelleNavigationsbereich("Lesen");
        SideNav kontoNav = erstelleNavigationsbereich("Mein Konto");
        SideNav handelNav = erstelleNavigationsbereich("Handel");
        SideNav adminNav = erstelleNavigationsbereich("Administration");
        adminNav.addClassName("admin-navigation");

        List<MenuEntry> menueEintraege = MenuConfiguration.getMenuEntries();

        menueEintraege.forEach(entry -> {
            double reihenfolge = entry.order() != null ? entry.order() : 0.0;

            SideNavItem item;
            if (entry.icon() != null) {
                item = new SideNavItem(
                        entry.title(),
                        entry.path(),
                        new SvgIcon(entry.icon())
                );
            } else {
                item = new SideNavItem(entry.title(), entry.path());
            }

            if (reihenfolge >= ORDER_ADMINISTRATION) {
                adminNav.addItem(item);
            } else if (reihenfolge >= ORDER_KONTO) {
                kontoNav.addItem(item);
            } else if (reihenfolge >= ORDER_HANDEL) {
                handelNav.addItem(item);
            } else if (reihenfolge >= ORDER_LESEN) {
                lesenNav.addItem(item);
            } else {
                entdeckenNav.addItem(item);
            }
        });

        // Bereiche ohne Seiten werden nicht angezeigt
        for (SideNav bereich : List.of(entdeckenNav, lesenNav, handelNav, kontoNav, adminNav)) {
            if (!bereich.getItems().isEmpty()) {
                nav.add(bereich);
            }
        }

        return nav;
    }

    /**
     * Baut den rechten Teil der oberen Leiste für angemeldete Benutzer Einstellungen-Button und
     * Benutzermenü mit Avatar, sonst Links zum Anmelden und Registrieren.
     *
     * @return Benutzermenü
     */
    private Div erstelleBenutzermenue() {
        Div layout = new Div();

        Optional<User> angemeldeterBenutzer = authenticatedUser.get();

        if (angemeldeterBenutzer.isPresent()) {
            User benutzer = angemeldeterBenutzer.get();
            String anzeigename = profilAnzeigename(benutzer);

            benutzerAvatar = new Avatar(anzeigename);
            // Initialen aus Vor-/Nachname, damit sie zum Platzhalterbild der Profilseite passen
            benutzerAvatar.setAbbreviation(avatarInitialen(benutzer));

            byte[] profilbild = benutzer.getProfil() != null
                    ? benutzer.getProfil().getProfilbild()
                    : null;
            aktualisiereProfilbild(profilbild, null);

            benutzerAvatar.getElement().setAttribute("tabindex", "-1");

            Button einstellungenButton = new Button(VaadinIcon.COG.create());
            einstellungenButton.setAriaLabel("Kontoeinstellungen");
            einstellungenButton.setTooltipText("Kontoeinstellungen");
            einstellungenButton.addClassName("einstellungen-button");

            einstellungenButton.addClickListener(event ->
                    getUI().ifPresent(ui -> ui.navigate("konto-einstellungen"))
            );

            MenuBar benutzerMenue = new MenuBar();
            benutzerMenue.setThemeName("tertiary-inline contrast");

            MenuItem benutzerName = benutzerMenue.addItem("");

            Div benutzerAnzeige = new Div();
            benutzerAnzeige.add(benutzerAvatar);
            benutzerNameSpan = new Span(anzeigename);
            benutzerAnzeige.add(benutzerNameSpan);
            benutzerAnzeige.add(new Icon("lumo", "dropdown"));
            benutzerAnzeige.addClassName("benutzer-anzeige");

            benutzerName.add(benutzerAnzeige);
            benutzerName.getSubMenu().addItem(
                    "Abmelden",
                    event -> authenticatedUser.logout()
            );

            layout.add(einstellungenButton, benutzerMenue);
        } else {
            Anchor loginLink = new Anchor("login", "Anmelden");

            Anchor registerLink = new Anchor("registrieren", "Registrieren");

            layout.add(loginLink, registerLink);
        }

        layout.addClassName("benutzer-menue");
        return layout;
    }

    private String profilAnzeigename(User benutzer) {
        if (benutzer.getProfil() == null) {
            return "Nutzer";
        }

        String anzeigename = benutzer.getProfil().getAnzeigename();
        return anzeigename == null || anzeigename.isBlank()
                ? "Nutzer"
                : anzeigename;
    }

    /**
     * Initialen für den Avatar, aus demselben Vor-/Nachname-Verfahren wie das
     * Platzhalterbild auf der Profilseite.
     *
     * @param benutzer angemeldeter Benutzer
     * @return Initialen in Großbuchstaben
     */
    private String avatarInitialen(User benutzer) {
        Profil profil = benutzer.getProfil();

        if (profil == null) {
            return "?";
        }

        return ProfilbildUtil.erstelleKuerzel(
                profil.getVorname(),
                profil.getNachname()
        );
    }

    /**
     * Erzeugt das Logo aus Bild und Schriftzug.
     *
     * @return Logo
     */
    private Component erstelleLogo() {
        Image logoImage = new Image("icons/logo.png", "Readly Logo");
        logoImage.addClassName("logo-image");

        Span logoText = new Span("Readly");
        logoText.addClassName("logo-text");

        Div logoDiv = new Div(logoImage, logoText);
        logoDiv.addClassName("logo");

        return logoDiv;
    }

    /**
     * Erzeugt einen leeren Navigationsbereich mit Überschrift.
     *
     * @param ueberschrift Überschrift des Bereichs
     * @return Navigationsbereich
     */
    private SideNav erstelleNavigationsbereich(String ueberschrift) {
        SideNav sideNav = new SideNav(ueberschrift);
        sideNav.addClassName("seiten-navigation");
        return sideNav;
    }
}
