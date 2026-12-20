package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.konto.entity.AutorVerifizierungStatus;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.RolleRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutorVerifizierungServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AutorRepository autorRepository;

    @Mock
    private RolleRepository rolleRepository;

    @Mock
    private AuthenticatedUser authenticatedUser;

    @InjectMocks
    private AutorVerifizierungService verifizierungService;

    // Autorenanträge setzen ein vollständiges Profil voraus
    private User erstelleUserMitProfil() {
        User user = new User();
        user.setProfil(new Profil(null, "Testname", "Vorname", "Nachname", null, null));
        return user;
    }

    @Test
    void antragStellenSetztStatusAufPendingUndSpeichertDaten() {
        User user = erstelleUserMitProfil();
        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        verifizierungService.antragStellen("  Marc-Uwe Kling  ", "  Autor der Känguru-Chroniken  ");

        assertThat(user.getAutorVerifizierungStatus()).isEqualTo(AutorVerifizierungStatus.PENDING);
        assertThat(user.getAutorAntragName()).isEqualTo("Marc-Uwe Kling");
        assertThat(user.getAutorAntragBegruendung()).isEqualTo("Autor der Känguru-Chroniken");
        verify(userRepository).save(user);
    }

    @Test
    void antragStellenVerhindertDoppeltenAntragWennBereitsPending() {
        User user = erstelleUserMitProfil();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> verifizierungService.antragStellen("Name", "Grund"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("wird bereits geprüft");
    }

    @Test
    void antragFreigebenVerknuepftAutorUndVergibtAuthorRolle() {
        User user = new User();
        user.setAutorAntragName("Cornelia Funke");
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);

        Rolle authorRolle = mock(Rolle.class);

        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(autorRepository.findAll()).thenReturn(List.of());
        when(autorRepository.save(any(Autor.class))).thenAnswer(inv -> inv.getArgument(0));
        when(rolleRepository.findByName(RoleType.AUTHOR)).thenReturn(Optional.of(authorRolle));

        verifizierungService.antragFreigeben(7L);

        assertThat(user.getAutorVerifizierungStatus()).isEqualTo(AutorVerifizierungStatus.VERIFIED);
        assertThat(user.getAutor()).isNotNull();
        assertThat(user.getAutor().getName()).isEqualTo("Cornelia Funke");
        assertThat(user.getRolle()).isEqualTo(authorRolle);
        verify(userRepository).save(user);
    }

    @Test
    void antragAblehnenSetztStatusAufRejected() {
        User user = new User();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.PENDING);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));

        verifizierungService.antragAblehnen(7L);

        assertThat(user.getAutorVerifizierungStatus()).isEqualTo(AutorVerifizierungStatus.REJECTED);
        verify(userRepository).save(user);
    }

    @Test
    void antragStellenWirftAccessDeniedWennNichtEingeloggt() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> verifizierungService.antragStellen("Name", "Grund"))
                .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
    }

    @Test
    void antragStellenWirftExceptionWennBereitsVerifiziert() {
        User user = erstelleUserMitProfil();
        user.setAutorVerifizierungStatus(AutorVerifizierungStatus.VERIFIED);
        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> verifizierungService.antragStellen("Name", "Grund"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("bereits als Autor/in verifiziert");
    }

    @Test
    void antragStellenWirftExceptionBeiLeeremKuenstlernamen() {
        User user = erstelleUserMitProfil();
        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(userRepository.findById(any())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> verifizierungService.antragStellen("   ", "Grund"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void antragFreigebenBehaeltAdminRolleBei() {
        User admin = new User();
        admin.setAutorAntragName("Admin Autor");
        Rolle adminRolle = mock(Rolle.class);
        when(adminRolle.getName()).thenReturn(RoleType.ADMIN);
        admin.setRolle(adminRolle);

        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(autorRepository.findAll()).thenReturn(List.of());
        when(autorRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        verifizierungService.antragFreigeben(1L);

        assertThat(admin.getRolle()).isEqualTo(adminRolle);
        verify(rolleRepository, never()).findByName(RoleType.AUTHOR);
    }

    @Test
    void antragAblehnenWirftExceptionWennUserNichtExistiert() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> verifizierungService.antragAblehnen(99L))
                .isInstanceOf(IllegalArgumentException.class);
    }
}