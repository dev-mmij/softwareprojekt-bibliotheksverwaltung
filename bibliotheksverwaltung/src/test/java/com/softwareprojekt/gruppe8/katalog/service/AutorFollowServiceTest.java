package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.AutorFollow;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutorFollowServiceTest {

    @Mock
    private AutorRepository autorRepository;

    @Mock
    private BuchRepository buchRepository;

    @Mock
    private AutorFollowRepository autorFollowRepository;

    @Mock
    private AuthenticatedUser authenticatedUser;

    @InjectMocks
    private AutorFollowService autorFollowService;

    @Test
    void toggleFollowWirftAccessDeniedWennNichtEingeloggt() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());

        assertThatThrownBy(() -> autorFollowService.toggleFollow(1L))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void toggleFollowErstelltFollowWennNochNichtGefolgt() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(10L);
        Autor autor = new Autor();

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(autorFollowRepository.existsByUserIdAndAutorId(10L, 5L)).thenReturn(false);
        when(autorRepository.findById(5L)).thenReturn(Optional.of(autor));

        boolean result = autorFollowService.toggleFollow(5L);

        assertThat(result).isTrue();
        verify(autorFollowRepository).save(any(AutorFollow.class));
    }

    @Test
    void toggleFollowEntferntFollowWennBereitsGefolgt() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(10L);

        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(autorFollowRepository.existsByUserIdAndAutorId(10L, 5L)).thenReturn(true);

        boolean result = autorFollowService.toggleFollow(5L);

        assertThat(result).isFalse();
        verify(autorFollowRepository).deleteByUserIdAndAutorId(10L, 5L);
        verify(autorFollowRepository, never()).save(any());
    }

    @Test
    void getFollowerCountDelegiertAnRepository() {
        when(autorFollowRepository.countByAutorId(5L)).thenReturn(42L);

        assertThat(autorFollowService.getFollowerCount(5L)).isEqualTo(42L);
    }

    @Test
    void findAutorByIdGibtEmptyBeiNullZurueck() {
        assertThat(autorFollowService.findAutorById(null)).isEmpty();
        verify(autorRepository, never()).findById(any());
    }

    @Test
    void findBuecherVonAutorFiltertKorrektNachAutorId() {
        Autor gesuchterAutor = mock(Autor.class);
        when(gesuchterAutor.getId()).thenReturn(5L);

        Autor andererAutor = mock(Autor.class);
        when(andererAutor.getId()).thenReturn(9L);

        Buch b1 = new Buch();
        b1.setAutoren(java.util.Set.of(gesuchterAutor));

        Buch b2 = new Buch();
        b2.setAutoren(java.util.Set.of(andererAutor));

        Buch b3 = new Buch();
        b3.setAutoren(null);

        when(buchRepository.findAll()).thenReturn(List.of(b1, b2, b3));

        assertThat(autorFollowService.findBuecherVonAutor(5L)).containsExactly(b1);
    }

    @Test
    void isFollowingGibtFalseZurueckWennNichtEingeloggt() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());

        assertThat(autorFollowService.isFollowing(5L)).isFalse();
    }

    @Test
    void toggleFollowWirftExceptionWennAutorNichtExistiert() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(10L);
        when(authenticatedUser.get()).thenReturn(Optional.of(user));
        when(autorFollowRepository.existsByUserIdAndAutorId(10L, 99L)).thenReturn(false);
        when(autorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> autorFollowService.toggleFollow(99L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Autor nicht gefunden");
    }

    @Test
    void ladeGefolgteAutorIdsGibtLeeresSetBeiNullZurueck() {
        assertThat(autorFollowService.ladeGefolgteAutorIds(null)).isEmpty();
        verify(autorFollowRepository, never()).findAutorIdsByUserId(any());
    }
}