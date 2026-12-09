package com.softwareprojekt.gruppe8.common.views;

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

    private final AuthenticatedUser authenticatedUser;
    private Avatar userAvatar;
    private Span userNameSpan;

    /**
     * Erzeugt das Layout mit Seitenleiste und oberer Leiste.
     *
     * @param authenticatedUser liefert den angemeldeten Benutzer für das Benutzermenü
     * @param accessChecker     Prüfung der Zugriffsrechte (von Vaadin übergeben)
     */
    public MainLayout(
            AuthenticatedUser authenticatedUser,
            com.vaadin.flow.server.auth.AccessAnnotationChecker accessChecker
    ) {
        this.authenticatedUser = authenticatedUser;

        // Obere Leiste über die volle Breite, Seitenleiste darunter
        setPrimarySection(Section.NAVBAR);
        addDrawerContent();
        addHeaderContent();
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
        if (userAvatar == null || profilbild == null || profilbild.length == 0) {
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

        userAvatar.setImageHandler(imageHandler);
    }

    public void aktualisiereAnzeigename(String anzeigename) {
        if (userNameSpan != null) {
            userNameSpan.setText(anzeigename);
        }
        if (userAvatar != null) {
            userAvatar.setName(anzeigename);
        }
    }

    /**
     * Fügt den Button zum Ein- und Ausklappen der Seitenleiste, das Logo und das Benutzermenü
     * in die obere Leiste ein.
     */
    private void addHeaderContent() {
        DrawerToggle toggle = new DrawerToggle();
        toggle.setAriaLabel("Menu toggle");

        addToNavbar(toggle, createLogo(), createUserMenu());
    }

    /**
     * Fügt die Navigation in die Seitenleiste ein. Der Scroller sorgt dafür, dass sie bei vielen
     * Einträgen scrollbar bleibt.
     */
    private void addDrawerContent() {
        addToDrawer(new Scroller(createNavigation()));
    }

    /**
     * Baut die Seitenleiste aus allen Seiten mit {@code @Menu}-Annotation. Der Administrationsbereich
     * wird nur angezeigt, wenn der Benutzer mindestens eine Admin-Seite sehen darf.
     *
     * @return Navigation mit allen Bereichen
     */
    private Div createNavigation() {
        Div nav = new Div();
        nav.addClassName("navigation");

        SideNav entdeckenNav = createSideNavGroup("Entdecken");
        SideNav lesenNav = createSideNavGroup("Lesen");
        SideNav kontoNav = createSideNavGroup("Mein Konto");
        SideNav handelNav = createSideNavGroup("Handel");
        SideNav adminNav = createSideNavGroup("Administration");
        adminNav.addClassName("admin-navigation");

        List<MenuEntry> menuEntries = MenuConfiguration.getMenuEntries();

        menuEntries.forEach(entry -> {
            double placement = entry.order() != null ? entry.order() : 0.0;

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

            if (placement >= 900) {
                adminNav.addItem(item);
            } else if (placement >= 500) {
                kontoNav.addItem(item);
            } else if (placement >= 300) {
                handelNav.addItem(item);
            } else if (placement >= 200) {
                lesenNav.addItem(item);
            } else {
                entdeckenNav.addItem(item);
            }
        });

        nav.add(entdeckenNav, lesenNav, handelNav, kontoNav);

        if (!adminNav.getItems().isEmpty()) {
            nav.add(adminNav);
        }

        return nav;
    }

    /**
     * Baut den rechten Teil der oberen Leiste für angemeldete Benutzer Einstellungen-Button und
     * Benutzermenü mit Avatar, sonst Links zum Anmelden und Registrieren.
     *
     * @return Benutzermenü
     */
    private Div createUserMenu() {
        Div layout = new Div();

        Optional<User> maybeUser = authenticatedUser.get();

        if (maybeUser.isPresent()) {
            User user = maybeUser.get();
            String anzeigename = profilAnzeigename(user);

            userAvatar = new Avatar(anzeigename);

            byte[] profilbild = user.getProfil() != null
                    ? user.getProfil().getProfilbild()
                    : null;

            if (profilbild != null && profilbild.length > 0) {
                DownloadHandler imageHandler = DownloadHandler.fromInputStream(
                        event -> new DownloadResponse(
                                new ByteArrayInputStream(profilbild),
                                "profile-pic",
                                "image/jpeg",
                                profilbild.length
                        )
                );

                userAvatar.setImageHandler(imageHandler);
            }

            userAvatar.getElement().setAttribute("tabindex", "-1");

            Button settingsButton = new Button(VaadinIcon.COG.create());
            settingsButton.setAriaLabel("Kontoeinstellungen");
            settingsButton.setTooltipText("Kontoeinstellungen");
            settingsButton.addClassName("einstellungen-button");

            settingsButton.addClickListener(event ->
                    getUI().ifPresent(ui -> ui.navigate("konto-einstellungen"))
            );

            MenuBar userMenu = new MenuBar();
            userMenu.setThemeName("tertiary-inline contrast");

            MenuItem userName = userMenu.addItem("");

            Div userDisplay = new Div();
            userDisplay.add(userAvatar);
            userNameSpan = new Span(anzeigename);
            userDisplay.add(userNameSpan);
            userDisplay.add(new Icon("lumo", "dropdown"));
            userDisplay.addClassName("benutzer-anzeige");

            userName.add(userDisplay);
            userName.getSubMenu().addItem(
                    "Abmelden",
                    event -> authenticatedUser.logout()
            );

            layout.add(settingsButton, userMenu);
        } else {
            Anchor loginLink = new Anchor("login", "Anmelden");
            loginLink.setText("Anmelden");

            Anchor registerLink = new Anchor("registrieren", "Registrieren");
            registerLink.setText("Registrieren");

            layout.add(loginLink, registerLink);
        }

        layout.addClassName("benutzer-menue");
        return layout;
    }

    private String profilAnzeigename(User user) {
        if (user.getProfil() == null) {
            return "Nutzer";
        }

        String anzeigename = user.getProfil().getAnzeigename();
        return anzeigename == null || anzeigename.isBlank()
                ? "Nutzer"
                : anzeigename;
    }

    /**
     * Erzeugt das Logo aus Bild und Schriftzug.
     *
     * @return Logo
     */
    private Component createLogo() {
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
     * @param header Überschrift des Bereichs
     * @return Navigationsbereich
     */
    private SideNav createSideNavGroup(String header) {
        SideNav sideNav = new SideNav(header);
        sideNav.addClassName("seiten-navigation");
        return sideNav;
    }
}