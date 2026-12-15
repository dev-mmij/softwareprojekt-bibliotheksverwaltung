package com.softwareprojekt.gruppe8.katalog.config;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.entity.Genre;
import com.softwareprojekt.gruppe8.katalog.entity.Verlag;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.katalog.repository.GenreRepository;
import com.softwareprojekt.gruppe8.katalog.repository.VerlagRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.CommandLineRunner;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KatalogDataInitializerTest {

    @Mock
    private BuchRepository buchRepo;

    @Mock
    private AutorRepository autorRepo;

    @Mock
    private GenreRepository genreRepo;

    @Mock
    private VerlagRepository verlagRepo;

    @Test
    void importiertBuecherAusCsvWennDatenbankLeerIst() throws Exception {
        when(buchRepo.findAll()).thenReturn(List.of());
        when(verlagRepo.findAll()).thenReturn(List.of());
        when(autorRepo.findAll()).thenReturn(List.of());
        when(genreRepo.findAll()).thenReturn(List.of());

        when(verlagRepo.save(any(Verlag.class))).thenAnswer(inv -> inv.getArgument(0));
        when(autorRepo.save(any(Autor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(genreRepo.save(any(Genre.class))).thenAnswer(inv -> inv.getArgument(0));

        KatalogDataInitializer initializer = new KatalogDataInitializer();
        CommandLineRunner runner = initializer.initKatalogDaten(buchRepo, autorRepo, genreRepo, verlagRepo);
        runner.run();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Buch>> buecherCaptor = ArgumentCaptor.forClass(List.class);
        verify(buchRepo).saveAll(buecherCaptor.capture());

        List<Buch> importierteBuecher = buecherCaptor.getValue();
        assertThat(importierteBuecher).isNotEmpty();
        assertThat(importierteBuecher.get(0).getTitel()).isNotBlank();
        assertThat(importierteBuecher.get(0).getIsbn()).isNotBlank();
    }

    @Test
    void ueberspringtBereitsVorhandeneIsbnsOhneDuplikateAnzulegen() throws Exception {
        // Erst einmal normal importieren, um alle ISBNs aus der CSV zu ermitteln
        when(buchRepo.findAll()).thenReturn(List.of());
        when(verlagRepo.findAll()).thenReturn(List.of());
        when(autorRepo.findAll()).thenReturn(List.of());
        when(genreRepo.findAll()).thenReturn(List.of());
        when(verlagRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(autorRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(genreRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        KatalogDataInitializer initializer = new KatalogDataInitializer();
        initializer.initKatalogDaten(buchRepo, autorRepo, genreRepo, verlagRepo).run();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Buch>> captor = ArgumentCaptor.forClass(List.class);
        verify(buchRepo).saveAll(captor.capture());
        List<Buch> alleBuecher = captor.getValue();

        // Zweiter Durchlauf: Alle Bücher sind bereits in der DB vorhanden
        reset(buchRepo);
        when(buchRepo.findAll()).thenReturn(alleBuecher);

        initializer.initKatalogDaten(buchRepo, autorRepo, genreRepo, verlagRepo).run();

        verify(buchRepo, never()).saveAll(any());
    }
}