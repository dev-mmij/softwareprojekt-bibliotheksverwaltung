package com.softwareprojekt.gruppe8.katalog.views;

import com.softwareprojekt.gruppe8.common.views.MainLayout;
import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.service.AutorFollowService;
import com.softwareprojekt.gruppe8.katalog.service.AutorProfilService;
import com.softwareprojekt.gruppe8.katalog.views.components.autor.AutorBearbeitenDialog;
import com.softwareprojekt.gruppe8.katalog.views.components.autor.AutorBuecherGrid;
import com.softwareprojekt.gruppe8.katalog.views.components.autor.AutorHeaderCard;
import com.vaadin.flow.component.dependency.StyleSheet;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.notification.NotificationVariant;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import jakarta.annotation.security.PermitAll;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

@Route(value = "autor", layout = MainLayout.class)
@PageTitle("Autorenprofil | Readly")
@StyleSheet("./styles/katalog/autordetails.css")
@PermitAll
public class AutorDetailsView extends Div implements HasUrlParameter<Long>, BeforeEnterObserver {

    private final AutorFollowService autorFollowService;
    private final AutorProfilService autorProfilService;
    private final Div container = new Div();
    private Long autorId;

    public AutorDetailsView(AutorFollowService autorFollowService,
                            AutorProfilService autorProfilService) {
        this.autorFollowService = autorFollowService;
        this.autorProfilService = autorProfilService;

        addClassName("autor-details-view");
        container.addClassName("autor-details-container");
        add(container);
    }

    @Override
    public void setParameter(BeforeEvent event, Long parameter) {
        this.autorId = parameter;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        renderPage();
    }

    private void renderPage() {
        container.removeAll();

        Optional<Autor> autorOpt = autorFollowService.findAutorById(autorId);
        if (autorOpt.isEmpty()) {
            Paragraph notFound = new Paragraph("Autorin oder Autor wurde nicht gefunden.");
            notFound.addClassName("autor-empty-hint");
            container.add(notFound);
            return;
        }

        Autor autor = autorOpt.get();
        List<Buch> buecher = autorFollowService.findBuecherVonAutor(autor.getId());
        long followerCount = autorFollowService.getFollowerCount(autor.getId());
        boolean following = autorFollowService.isFollowing(autor.getId());
        boolean istEigeneSeite = autorProfilService.istEigeneAutorSeite(autor.getId());

        AutorHeaderCard[] headerHolder = new AutorHeaderCard[1];
        headerHolder[0] = new AutorHeaderCard(
                autor,
                buecher.size(),
                followerCount,
                following,
                istEigeneSeite,
                () -> handleToggleFollow(autor, headerHolder[0]),
                () -> openEditDialog(autor)
        );

        AutorBuecherGrid buecherGrid = new AutorBuecherGrid(autor.getName(), buecher);
        container.add(headerHolder[0], buecherGrid);
    }

    private void openEditDialog(Autor autor) {
        AutorBearbeitenDialog dialog = new AutorBearbeitenDialog(autor, (name, bio, website) -> {
            try {
                autorProfilService.aktualisiereAutorProfil(autor.getId(), name, bio, website);
                Notification.show("Autorenseite wurde aktualisiert.", 3000, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_SUCCESS);
                renderPage();
            } catch (Exception ex) {
                Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER)
                        .addThemeVariants(NotificationVariant.LUMO_ERROR);
            }
        });
        dialog.open();
    }

    private void handleToggleFollow(Autor autor, AutorHeaderCard headerCard) {
        try {
            boolean nowFollowing = autorFollowService.toggleFollow(autor.getId());
            long updatedCount = autorFollowService.getFollowerCount(autor.getId());
            headerCard.updateFollowState(nowFollowing, updatedCount);

            String msg = nowFollowing
                    ? "Du folgst jetzt " + autor.getName() + "."
                    : "Du folgst " + autor.getName() + " nicht mehr.";
            Notification.show(msg, 3000, Notification.Position.TOP_CENTER)
                    .addThemeVariants(NotificationVariant.LUMO_CONTRAST);
        } catch (AccessDeniedException ex) {
            Notification.show(ex.getMessage(), 3500, Notification.Position.TOP_CENTER)
                    .addThemeVariants(NotificationVariant.LUMO_ERROR);
        }
    }
}