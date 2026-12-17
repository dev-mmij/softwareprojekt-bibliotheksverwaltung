package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.NewsEntryDto;
import com.softwareprojekt.gruppe8.bewertung.entity.NewsEntry;
import com.softwareprojekt.gruppe8.bewertung.repository.NewsEntryRepository;
import com.softwareprojekt.gruppe8.konto.entity.Profil;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.Rolle;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prüft Administratoren, Versionsprüfung und Fehlerfälle.
 *
 * @author Moritz Rohla
 */
@ExtendWith(MockitoExtension.class)
class NewsEntryServiceTest {

    @Mock
    private NewsEntryRepository newsEntryRepository;
    @Mock
    private AuthenticatedUser authenticatedUser;
    @Mock
    private UserRepository userRepository;
    @Mock
    private User currentUser;

    private NewsEntryService service;

    @BeforeEach
    void setUp() {
        service = new NewsEntryService(newsEntryRepository, authenticatedUser, userRepository);
    }

    private void adminAngemeldet() {
        Rolle rolle = mock(Rolle.class);
        when(rolle.getName()).thenReturn(RoleType.ADMIN);
        when(currentUser.getRolle()).thenReturn(rolle);
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
    }

    private NewsEntry vorhandenerEintrag() {
        NewsEntry entry = new NewsEntry();
        entry.setTitle("Alt");
        entry.setText("Alter Text");
        entry.setAuthor(currentUser);
        return entry;
    }

    @Test
    void createNewsEntry_ohneRolle_wirftAccessDenied() {
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
        assertThrows(AccessDeniedException.class, () -> service.createNewsEntry("Titel", "Text"));
        verify(newsEntryRepository, never()).saveAndFlush(any());
    }

    @Test
    void createNewsEntry_alsAdmin_speichertMitAutor() {
        adminAngemeldet();
        Profil profil = mock(Profil.class);
        when(profil.getAnzeigename()).thenReturn("Admin");
        when(currentUser.getProfil()).thenReturn(profil);
        when(newsEntryRepository.saveAndFlush(any(NewsEntry.class))).thenAnswer(a -> a.getArgument(0));

        NewsEntryDto ergebnis = service.createNewsEntry("Wartung", "Am Sonntag nicht erreichbar");

        assertEquals("Wartung", ergebnis.title());
        assertEquals("Am Sonntag nicht erreichbar", ergebnis.text());
        assertEquals("Admin", ergebnis.authorName());
    }

    @Test
    void updateNewsEntry_veralteteVersion_wirftOptimisticLockingFailure() {
        adminAngemeldet();
        NewsEntry entry = vorhandenerEintrag();
        when(newsEntryRepository.findById(1L)).thenReturn(Optional.of(entry));

        int falscheVersion = entry.getVersion() + 1;
        assertThrows(OptimisticLockingFailureException.class,
                () -> service.updateNewsEntry(1L, falscheVersion, "Neu", "Neuer Text"));
        verify(newsEntryRepository, never()).saveAndFlush(any());
    }

    @Test
    void deleteNewsEntry_passendeVersion_loeschtEintrag() {
        adminAngemeldet();
        NewsEntry entry = vorhandenerEintrag();
        when(newsEntryRepository.findById(1L)).thenReturn(Optional.of(entry));

        service.deleteNewsEntry(1L, entry.getVersion());

        verify(newsEntryRepository).delete(entry);
        verify(newsEntryRepository).flush();
    }
}