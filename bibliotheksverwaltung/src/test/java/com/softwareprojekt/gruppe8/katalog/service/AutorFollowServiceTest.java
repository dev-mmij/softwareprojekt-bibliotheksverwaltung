package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.AutorFollow;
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
}