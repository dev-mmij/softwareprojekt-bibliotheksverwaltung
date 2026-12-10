package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

public class AutorHeaderCard extends Div {

    private final Span followerCountSpan = new Span();
    private final Button followButton = new Button();

    public AutorHeaderCard(Autor autor,
                           int anzahlBuecher,
                           long initialFollowers,
                           boolean initialFollowing,
                           boolean istEigeneSeite,
                           Runnable onToggleFollow,
                           Runnable onEditProfil) {
        addClassName("autor-header-card");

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

        if (autor.getWebsite() != null && !autor.getWebsite().isBlank()) {
            Anchor websiteLink = new Anchor(autor.getWebsite(), autor.getWebsite());
            websiteLink.setTarget("_blank");
            websiteLink.addClassName("autor-website-link");
            infoBlock.add(websiteLink);
        }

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