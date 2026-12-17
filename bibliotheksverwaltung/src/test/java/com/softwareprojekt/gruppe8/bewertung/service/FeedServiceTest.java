package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.AnnouncementEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.RatingEntry;
import com.softwareprojekt.gruppe8.bewertung.repository.FeedRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.FeedRepository.FeedActivityRow;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.entity.records.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prüft Feed ohne Freunde, Aufbau der Einträge und Namensauswahl.
 *
 * @author Moritz Rohla
 */
@ExtendWith(MockitoExtension.class)
class FeedServiceTest {

    private static final Instant ZEIT = Instant.parse("2026-12-07T19:45:00Z");

    @Mock
    private FeedRepository feedRepository;
    @Mock
    private FreundschaftService freundschaftService;
    @Mock
    private BuchRepository buchRepository;
    @Mock
    private AuthenticatedUser authenticatedUser;
    @Mock
    private UserRepository userRepository;
    @Mock
    private User currentUser;

    private FeedService service;

    @BeforeEach
    void setUp() {
        service = new FeedService(feedRepository, freundschaftService, buchRepository,
                authenticatedUser, userRepository);
        lenient().when(currentUser.getId()).thenReturn(1L);
    }

    private void angemeldet() {
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
    }

    private Page<FeedActivityRow> seite(FeedActivityRow zeile) {
        return new PageImpl<>(List.of(zeile), PageRequest.of(0, 20), 1);
    }

    private FeedActivityRow bewertungsZeile(long actorId) {
        FeedActivityRow zeile = mock(FeedActivityRow.class);
        when(zeile.getActivityType()).thenReturn("RATING");
        when(zeile.getActivityId()).thenReturn(3L);
        when(zeile.getActorId()).thenReturn(actorId);
        when(zeile.getBuchId()).thenReturn(7L);
        when(zeile.getStars()).thenReturn(4);
        when(zeile.getCreatedAt()).thenReturn(ZEIT);
        return zeile;
    }

    private void buchVorhanden() {
        Buch buch = mock(Buch.class);
        when(buch.getId()).thenReturn(7L);
        when(buch.getTitel()).thenReturn("Dune");
        when(buchRepository.findAllById(List.of(7L))).thenReturn(List.of(buch));
    }

    @Test
    void getFeed_ohneFreunde_zeigtNurAnkuendigungen() {
        angemeldet();
        when(freundschaftService.findeFreundeFuerAnzeige(currentUser)).thenReturn(List.of());
        FeedActivityRow zeile = mock(FeedActivityRow.class);
        when(zeile.getActivityType()).thenReturn("ANNOUNCEMENT");
        when(zeile.getActivityId()).thenReturn(1L);
        when(zeile.getBuchId()).thenReturn(null);
        when(zeile.getAnnouncementTitle()).thenReturn("Wartung");
        when(zeile.getAnnouncementText()).thenReturn("Am Sonntag nicht erreichbar");
        when(zeile.getCreatedAt()).thenReturn(ZEIT);
        when(feedRepository.findAnnouncementsForFeed(any(Pageable.class))).thenReturn(seite(zeile));

        Page<FeedEntryDto> ergebnis = service.getFeed(0, 20);

        AnnouncementEntry ankuendigung = assertInstanceOf(AnnouncementEntry.class,
                ergebnis.getContent().get(0));
        assertEquals("Wartung", ankuendigung.title());
        assertEquals("Am Sonntag nicht erreichbar", ankuendigung.text());
        verify(feedRepository, never()).findFeedForFriends(any(), any());
    }

    @Test
    void getFeed_bewertungEinesFreundes_enthaeltAnzeigenameSterneUndBuch() {
        angemeldet();
        FreundAnzeige freund = new FreundAnzeige(2L, "ClaraLiest", null, LocalDateTime.now(), 0L, false);
        when(freundschaftService.findeFreundeFuerAnzeige(currentUser)).thenReturn(List.of(freund));
        FeedActivityRow zeile = bewertungsZeile(2L);
        when(feedRepository.findFeedForFriends(any(), any(Pageable.class)))
                .thenReturn(seite(zeile));
        buchVorhanden();

        Page<FeedEntryDto> ergebnis = service.getFeed(0, 20);

        RatingEntry bewertung = assertInstanceOf(RatingEntry.class, ergebnis.getContent().get(0));
        assertEquals("ClaraLiest", bewertung.actor().name());
        assertEquals(4, bewertung.stars());
        assertEquals("Dune", bewertung.book().titel());
    }

}