package com.softwareprojekt.gruppe8.katalog.entity;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BuchTest {

    @Test
    void gibtPlaceholderZurueckWennIsbnFehltOderLeerIst() {
        Buch buchOhneIsbn = new Buch();
        assertThat(buchOhneIsbn.getCoverUrl()).isEqualTo("/images/cover-placeholder.png");

        buchOhneIsbn.setIsbn("   ");
        assertThat(buchOhneIsbn.getCoverUrl()).isEqualTo("/images/cover-placeholder.png");
    }

    @Test
    void gibtLokalesCoverZurueckWennDateiInResourcesExistiert() {
        Buch buch = new Buch();
        // ISBN aus eurem lokalen covers-Ordner (mit Bindestrich getestet)
        buch.setIsbn("978-0070141698");

        assertThat(buch.getCoverUrl()).isEqualTo("/images/covers/9780070141698.webp");
    }

    @Test
    void gibtOpenLibraryFallbackZurueckWennKeinLokalesCoverExistiert() {
        Buch buch = new Buch();
        buch.setIsbn("978-0000000000");

        assertThat(buch.getCoverUrl())
                .isEqualTo("https://covers.openlibrary.org/b/isbn/9780000000000-L.jpg?default=false");
    }
}
