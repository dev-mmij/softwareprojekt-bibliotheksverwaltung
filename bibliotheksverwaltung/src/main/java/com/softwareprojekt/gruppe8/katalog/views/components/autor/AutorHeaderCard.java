package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

/**
 * Kopfbereich (Header-Card) einer Autorenseite.
 * Zeigt Avatar-Initialen, Name, Verifizierungs-Badge, Biografie, optionalen Website-Link,
 * Statistiken (Bücher- und Follower-Anzahl) sowie je nach Rolle den Button zum Bearbeiten
 * des eigenen Profils oder zum Folgen/Entfolgen.
 * 
 * @author Marco Mijatovic
 */

public class AutorHeaderCard extends Div {

    private final Span followerCountSpan = new Span();
    private final Button followButton = new Button();

    /**
     * Erstellt die Header-Card und initialisiert alle Anzeige- und Interaktionselemente.
     *
     * @param autor            die darzustellende Autor-Entität
     * @param anzahlBuecher    Anzahl der veröffentlichten Bücher des Autors
     * @param initialFollowers anfängliche Follower-Anzahl
     * @param initialFollowing true, wenn der aktuelle Nutzer dem Autor bereits folgt
     * @param istEigeneSeite   true, wenn der eingeloggte Nutzer seine eigene Autorenseite ansieht
     * @param onToggleFollow   Callback beim Klick auf den Folgen-/Gefolgt-Button
     * @param onEditProfil     Callback beim Klick auf den „Profil bearbeiten“-Button
     */
    public AutorHeaderCard(Autor autor,
                            int anzahlBuecher,
                            long initialFollowers,
                            boolean initialFollowing,
                            boolean istEigeneSeite,
                            Runnable onToggleFollow,
                            Runnable onEditProfil) {
        addClassName("autor-header-card");

        // Runder Avatar mit Initialen des Autors
        Div avatar = new Div();
        avatar.addClassName("autor-avatar-circle");
        avatar.setText(extractInitials(autor.getName()));

        H1 nameHeading = new H1(autor.getName());
        nameHeading.addClassName("autor-details-name");

        Span verifiedBadge = new Span("✓ Readly-Autor/in");
        verifiedBadge.addClassName("autor-verified-badge");

        Div nameRow = new Div(nameHeading, verifiedBadge);
        nameRow.addClassName("autor-name-row");

        String bioText = (autor.getBiografie() != null && !autor.getBiografie().isBlank())
                ? autor.getBiografie()
                : "Entdecke alle veröffentlichten Werke und Neuigkeiten von " + autor.getName() + " in der Readly-Bibliothek.";

        Paragraph bio = new Paragraph(bioText);
        bio.addClassName("autor-bio-text");

        Div infoBlock = new Div(nameRow, bio);
        infoBlock.addClassName("autor-info-block");

        // Optionalen Website-Link nur anzeigen, wenn er befüllt ist (in neuem Tab öffnen)
        if (autor.getWebsite() != null && !autor.getWebsite().isBlank()) {
            Anchor websiteLink = new Anchor(autor.getWebsite(), autor.getWebsite());
            websiteLink.setTarget("_blank");
            websiteLink.addClassName("autor-website-link");
            infoBlock.add(websiteLink);
        }

        // Statistik-Zeile: Anzahl der Bücher und Follower
        Span booksStat = new Span();
        Span booksCount = new Span(String.valueOf(anzahlBuecher));
        booksCount.addClassName("autor-stat-highlight");
        booksStat.add(booksCount, new Span(anzahlBuecher == 1 ? " veröffentlichtes Buch" : " veröffentlichte Bücher"));

        Span followerStat = new Span();
        followerCountSpan.setText(String.valueOf(initialFollowers));
        followerCountSpan.addClassName("autor-stat-highlight");
        followerStat.add(followerCountSpan, new Span(" Follower"));

        Div statsRow = new Div(booksStat, followerStat);
        statsRow.addClassName("autor-stats-row");
        infoBlock.add(statsRow);

        Div leftSide = new Div(avatar, infoBlock);
        leftSide.addClassName("autor-profile-left");

        // Rechte Spalte: „Profil bearbeiten“ für eigene Seite, sonst „Autor folgen“
        Div rightSide = new Div();
        rightSide.addClassName("autor-actions-col");

        if (istEigeneSeite) {
            Button editButton = new Button("Profil bearbeiten", VaadinIcon.EDIT.create());
            editButton.addClassName("autor-edit-btn");
            editButton.addClickListener(e -> onEditProfil.run());
            rightSide.add(editButton);
        } else {
            followButton.addClickListener(e -> onToggleFollow.run());
            updateFollowState(initialFollowing, initialFollowers);
            rightSide.add(followButton);
        }

        add(leftSide, rightSide);
    }

    /**
     * Aktualisiert die angezeigte Follower-Anzahl sowie Text, Icon und Styling
     * des Follow-Buttons nach einer Änderung des Follow-Status.
     */
    public void updateFollowState(boolean following, long followerCount) {
        followerCountSpan.setText(String.valueOf(followerCount));
        followButton.removeClassNames("autor-follow-btn", "autor-following-btn");

        if (following) {
            followButton.setText("Gefolgt");
            followButton.setIcon(VaadinIcon.CHECK.create());
            followButton.addClassName("autor-following-btn");
        } else {
            followButton.setText("Autor folgen");
            followButton.setIcon(VaadinIcon.PLUS.create());
            followButton.addClassName("autor-follow-btn");
        }
    }

    /**
     * Extrahiert bis zu zwei Großbuchstaben als Initialen aus einem Autorennamen.
     * Bei einem einzelnen Wort werden die ersten beiden Zeichen verwendet, bei mehreren
     * Wörtern der Anfangsbuchstabe des ersten und letzten Wortes.
     * 
     * @return Initialen in Großbuchstaben oder "?" bei leerem Namen
     */
    private String extractInitials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1)).toUpperCase();
    }
}