package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.katalog.repository.VerlagRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BuchServiceTest {

    @Mock
    private BuchRepository buchRepository;

    @Mock
    private AutorRepository autorRepository;

    @Mock
    private GenreRepository genreRepository;

    @Mock
    private VerlagRepository verlagRepository;

    @InjectMocks
    private BuchService buchService;

    @Test
    void searchByTitelLaedtAlleBuecherBeiLeeremSuchbegriff() {
        when(buchRepository.findAll()).thenReturn(List.of(new Buch(), new Buch()));

        List<Buch> result = buchService.searchByTitel("   ");

        assertThat(result).hasSize(2);
        verify(buchRepository).findAll();
        verify(buchRepository, never()).findByTitelContainingIgnoreCase(any());
    }

    @Test
    void saveBuchWirftExceptionBeiNull() {
        assertThatThrownBy(() -> buchService.saveBuch(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("darf nicht null sein");
    }

    @Test
    void veroeffentlicheBuchNutztVorhandenenAutorUndNormalisiertIsbn() {
        Autor bestehenderAutor = new Autor();
        bestehenderAutor.setName("Frank Herbert");

        Genre scifi = new Genre();
        scifi.setBezeichnung("Science-Fiction");

        when(autorRepository.findAll()).thenReturn(List.of(bestehenderAutor));
        when(genreRepository.findAll()).thenReturn(List.of(scifi));
        when(buchRepository.save(any(Buch.class))).thenAnswer(inv -> inv.getArgument(0));

        Buch gespeichert = buchService.veroeffentlicheBuch(
                "  Dune  ",
                "frank herbert",
                "Science-Fiction",
                "  Wüstenplanet Arrakis  ",
                "Deutsch",
                800,
                "978-3-608-93981-1"
        );

        assertThat(gespeichert.getTitel()).isEqualTo("Dune");
        assertThat(gespeichert.getBeschreibung()).isEqualTo("Wüstenplanet Arrakis");
        assertThat(gespeichert.getIsbn()).isEqualTo("9783608939811");
        assertThat(gespeichert.getAutoren()).containsExactly(bestehenderAutor);
        assertThat(gespeichert.getGenres()).containsExactly(scifi);
        verify(autorRepository, never()).save(any());
    }

    @Test
    void veroeffentlicheBuchLegtNeuenAutorAnWennNochNichtVorhanden() {
        when(autorRepository.findAll()).thenReturn(List.of());
        when(genreRepository.findAll()).thenReturn(List.of());
        when(autorRepository.save(any(Autor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(buchRepository.save(any(Buch.class))).thenAnswer(inv -> inv.getArgument(0));

        buchService.veroeffentlicheBuch("Neues Werk", "Neue Autorin", "Drama", "Text", "Deutsch", 200, "9781234567890");

        ArgumentCaptor<Autor> autorCaptor = ArgumentCaptor.forClass(Autor.class);
        verify(autorRepository).save(autorCaptor.capture());
        assertThat(autorCaptor.getValue().getName()).isEqualTo("Neue Autorin");
    }

    @Test
    void searchByTitelTrimmtSuchbegriffUndSuchtCaseInsensitive() {
        Buch buch = new Buch();
        buch.setTitel("Clean Code");
        when(buchRepository.findByTitelContainingIgnoreCase("Clean")).thenReturn(List.of(buch));

        List<Buch> result = buchService.searchByTitel("  Clean  ");

        assertThat(result).containsExactly(buch);
        verify(buchRepository).findByTitelContainingIgnoreCase("Clean");
    }

    @Test
    void deleteBuchIgnoriertNullUndLoeschtGueltigesBuch() {
        buchService.deleteBuch(null);
        verify(buchRepository, never()).delete(any());

        Buch buch = new Buch();
        buchService.deleteBuch(buch);
        verify(buchRepository).delete(buch);
    }

    @Test
    void getAlleAutorenNamenGibtAlphabetischSortierteListeZurueck() {
        Autor a1 = new Autor();
        a1.setName("Zweig");
        Autor a2 = new Autor();
        a2.setName("Allende");
        when(autorRepository.findAll()).thenReturn(List.of(a1, a2));

        assertThat(buchService.getAlleAutorenNamen()).containsExactly("Allende", "Zweig");
    }

    @Test
    void getAlleGenreBezeichnungenGibtAlphabetischSortierteListeZurueck() {
        Genre g1 = new Genre();
        g1.setBezeichnung("Thriller");
        Genre g2 = new Genre();
        g2.setBezeichnung("Biografie");
        when(genreRepository.findAll()).thenReturn(List.of(g1, g2));

        assertThat(buchService.getAlleGenreBezeichnungen()).containsExactly("Biografie", "Thriller");
    }

    @Test
    void veroeffentlicheBuchOhneIsbnUndOhneSeitenzahlSetztFelderNicht() {
        when(autorRepository.findAll()).thenReturn(List.of());
        when(genreRepository.findAll()).thenReturn(List.of());
        when(autorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(buchRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Buch result = buchService.veroeffentlicheBuch("Titel", "Autor", "UnbekanntesGenre", "Text", "Englisch", null, "   ");

        assertThat(result.getIsbn()).isNull();
        assertThat(result.getSeitenzahl()).isNull();
        assertThat(result.getGenres()).isEmpty();
    }
}