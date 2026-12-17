package com.softwareprojekt.gruppe8.katalog.views.components.autor;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class AutorHeaderCardTest {

    @Test
    void zeigtInitialenUndFallbackBioWennKeineBiografieGesetztIst() {
        Autor autor = new Autor();
        autor.setName("Cornelia Funke");

        AutorHeaderCard card = new AutorHeaderCard(autor, 3, 120, false, false, () -> {}, () -> {});

        Div avatar = findeKomponenten(card, Div.class).stream()
                .filter(d -> d.getClassNames().contains("autor-avatar-circle"))
                .findFirst()
                .orElseThrow();
        assertThat(avatar.getText()).isEqualTo("CF");

        Paragraph bio = findeKomponenten(card, Paragraph.class).get(0);
        assertThat(bio.getText()).contains("Entdecke alle veröffentlichten Werke").contains("Cornelia Funke");
    }

    @Test
    void zeigtProfilBearbeitenButtonAufEigenerSeiteUndLoestCallbackAus() {
        Autor autor = new Autor();
        autor.setName("Sebastian Fitzek");
        AtomicBoolean editGeklickt = new AtomicBoolean(false);

        AutorHeaderCard card = new AutorHeaderCard(autor, 5, 50, false, true, () -> {}, () -> editGeklickt.set(true));

        List<Button> buttons = findeKomponenten(card, Button.class);
        assertThat(buttons).hasSize(1);
        assertThat(buttons.get(0).getText()).isEqualTo("Profil bearbeiten");

        buttons.get(0).click();
        assertThat(editGeklickt).isTrue();
    }

    @Test
    void aktualisiertFollowButtonUndFollowerZaehlerBeiUpdateFollowState() {
        Autor autor = new Autor();
        autor.setName("Marc-Uwe Kling");
        AtomicBoolean followGeklickt = new AtomicBoolean(false);

        AutorHeaderCard card = new AutorHeaderCard(autor, 1, 10, false, false, () -> followGeklickt.set(true), () -> {});

        Button followBtn = findeKomponenten(card, Button.class).get(0);
        assertThat(followBtn.getText()).isEqualTo("Autor folgen");

        followBtn.click();
        assertThat(followGeklickt).isTrue();

        card.updateFollowState(true, 11);
        assertThat(followBtn.getText()).isEqualTo("Gefolgt");
        assertThat(followBtn.getClassNames()).contains("autor-following-btn");

        List<String> spanTexte = findeKomponenten(card, Span.class).stream().map(Span::getText).toList();
        assertThat(spanTexte).contains("11");
    }

    private <T extends Component> List<T> findeKomponenten(Component root, Class<T> type) {
        List<T> result = new ArrayList<>();
        sammle(root, type, result);
        return result;
    }

    private <T extends Component> void sammle(Component current, Class<T> type, List<T> target) {
        if (type.isInstance(current)) {
            target.add(type.cast(current));
        }
        current.getChildren().forEach(child -> sammle(child, type, target));
    }
}