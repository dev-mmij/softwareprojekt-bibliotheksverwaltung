package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutorProfilServiceTest {

    @Mock
    private AutorRepository autorRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuthenticatedUser authenticatedUser;

    @InjectMocks
    private AutorProfilService autorProfilService;

    @Test
    void istEigeneAutorSeiteGibtTrueFuerVerifiziertenBesitzerZurueck() {
        Autor autor = mock(Autor.class);
        when(autor.getId()).thenReturn(3L);

        User user = new User();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        user.setAutor(autor);

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        assertThat(autorProfilService.istEigeneAutorSeite(3L)).isTrue();
        assertThat(autorProfilService.istEigeneAutorSeite(99L)).isFalse();
    }

    @Test
    void aktualisiereAutorProfilWirftAccessDeniedFuerFremdeNutzer() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> autorProfilService.aktualisiereAutorProfil(3L, "Name", "Bio", "example.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void aktualisiereAutorProfilNormalisiertWebsiteUndSpeichertAenderungen() {
        Autor autor = spy(new Autor());
        when(autor.getId()).thenReturn(3L);

        User user = new User();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        user.setAutor(autor);

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(autorRepository.findById(3L)).thenReturn(Optional.of(autor));
        when(autorRepository.save(any(Autor.class))).thenAnswer(inv -> inv.getArgument(0));

        Autor aktualisiert = autorProfilService.aktualisiereAutorProfil(
                3L,
                "  Sebastian Fitzek  ",
                "  Thriller-Autor aus Berlin  ",
                "sebastianfitzek.de"
        );

        assertThat(aktualisiert.getName()).isEqualTo("Sebastian Fitzek");
        assertThat(aktualisiert.getBiografie()).isEqualTo("Thriller-Autor aus Berlin");
        assertThat(aktualisiert.getWebsite()).isEqualTo("https://sebastianfitzek.de");
    }

    @Test
    void istEigeneAutorSeiteGibtFalseBeiNullOderUnverifiziertemUserZurueck() {
        assertThat(autorProfilService.istEigeneAutorSeite(null)).isFalse();

        Autor autor = mock(Autor.class);
        User pendingUser = new User();
        pendingUser.setAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
        pendingUser.setAutor(autor);

        when(authenticatedUser.get()).thenReturn(Optional.of(pendingUser));
        when(userRepository.findById(any())).thenReturn(Optional.of(pendingUser));

        assertThat(autorProfilService.istEigeneAutorSeite(3L)).isFalse();
    }

    @Test
    void aktualisiereAutorProfilWirftExceptionBeiLeeremNamen() {
        Autor autor = mock(Autor.class);
        when(autor.getId()).thenReturn(3L);

        User user = new User();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        user.setAutor(autor);

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> autorProfilService.aktualisiereAutorProfil(3L, "   ", "Bio", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("darf nicht leer sein");
    }

    @Test
    void aktualisiereAutorProfilSetztWebsiteAufNullWennLeerUndBehaeltHttps() {
        Autor autor = spy(new Autor());
        when(autor.getId()).thenReturn(3L);

        User user = new User();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        user.setAutor(autor);

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(autorRepository.findById(3L)).thenReturn(Optional.of(autor));
        when(autorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        Autor ohneWebsite = autorProfilService.aktualisiereAutorProfil(3L, "Autor", null, "   ");
        assertThat(ohneWebsite.getWebsite()).isNull();

        Autor mitHttps = autorProfilService.aktualisiereAutorProfil(3L, "Autor", "Bio", "https://example.org");
        assertThat(mitHttps.getWebsite()).isEqualTo("https://example.org");
    }
}