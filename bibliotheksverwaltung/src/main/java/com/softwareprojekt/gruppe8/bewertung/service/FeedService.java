package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedActivityType;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.Actor;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.AnnouncementEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.BookInfo;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentLikeEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.RatingEntry;
import com.softwareprojekt.gruppe8.bewertung.repository.FeedRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.service.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Stellt den Newsfeed des angemeldeten Nutzers seitenweise zusammen: Aktivitäten der
 * Freunde und Ankündigungen werden mit Namen, Profilbildern, Buchdaten und Zeitangaben
 * aufbereitet.
 *
 * @author Moritz Rohla
 */

@Service
public class FeedService {

    private final FeedRepository feedRepository;
    private final FreundschaftService freundschaftService;
    private final BuchRepository buchRepository;
    private final AuthenticatedUser authenticatedUser;

    public FeedService(FeedRepository feedRepository,
                       FreundschaftService freundschaftService,
                       BuchRepository buchRepository,
                       AuthenticatedUser authenticatedUser) {
        this.feedRepository = feedRepository;
        this.freundschaftService = freundschaftService;
        this.buchRepository = buchRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<FeedEntryDto> getFeed(int page, int pageSize) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);

        PageRequest pageable = PageRequest.of(page, pageSize);
        Map<Long, FreundAnzeige> freundeNachId = new HashMap<>();
        for (FreundAnzeige freund : freundschaftService.findeFreundeFuerAnzeige(currentUser)) {
            if (!currentUser.getId().equals(freund.userId())) {
                freundeNachId.put(freund.userId(), freund);
            }
        }
        Page<FeedRepository.FeedActivityRow> aktivitaeten;
        if (freundeNachId.isEmpty()) {
            aktivitaeten = feedRepository.findAnnouncementsForFeed(pageable);
        } else {
            aktivitaeten = feedRepository.findFeedForFriends(freundeNachId.keySet(), pageable);
        }
        if (aktivitaeten.isEmpty()) {
            return new PageImpl<>(List.of(), pageable, aktivitaeten.getTotalElements());
        }

        List<Long> buchIds = aktivitaeten.getContent().stream()
                .map(FeedRepository.FeedActivityRow::getBuchId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Buch> buecherNachId = new HashMap<>();
        if (!buchIds.isEmpty()) {
            for (Buch buch : buchRepository.findAllById(buchIds)) {
                buecherNachId.put(buch.getId(), buch);
            }
        }

        return aktivitaeten.map(zeile -> erstelleDto(zeile, freundeNachId, buecherNachId));
    }

    private FeedEntryDto erstelleDto(FeedRepository.FeedActivityRow zeile,
                                     Map<Long, FreundAnzeige> freundeNachId,
                                     Map<Long, Buch> buecherNachId) {
        FeedActivityType type = FeedActivityType.valueOf(zeile.getActivityType());
        Long id = zeile.getActivityId();
        Instant zeit = zeile.getCreatedAt();

        return switch (type) {
            case ANNOUNCEMENT -> new AnnouncementEntry(id,
                    zeile.getAnnouncementTitle(), zeile.getAnnouncementText(), zeit);
            case RATING -> new RatingEntry(id,
                    erstelleActor(zeile, freundeNachId), erstelleBook(zeile, buecherNachId),
                    zeile.getStars(), zeit);
            case COMMENT -> new CommentEntry(id,
                    erstelleActor(zeile, freundeNachId), erstelleBook(zeile, buecherNachId),
                    zeile.getCommentText(), zeit);
            case COMMENT_LIKE -> new CommentLikeEntry(id,
                    erstelleActor(zeile, freundeNachId), erstelleBook(zeile, buecherNachId),
                    zeile.getCommentText(), zeile.getCommentAuthorName(), zeit);
        };
    }

    private Actor erstelleActor(FeedRepository.FeedActivityRow zeile,
                                Map<Long, FreundAnzeige> freundeNachId) {
        FreundAnzeige freund = freundeNachId.get(zeile.getActorId());
        if (freund == null) {
            throw new IllegalStateException("Die Feed-Daten konnten nicht vollstaendig zugeordnet werden.");
        }
        String name = freund.anzeigename();
        if (name == null || name.isBlank()) {
            name = freund.username();
        }
        return new Actor(freund.userId(), name, freund.profilbild());
    }

    private BookInfo erstelleBook(FeedRepository.FeedActivityRow zeile,
                                  Map<Long, Buch> buecherNachId) {
        Buch buch = buecherNachId.get(zeile.getBuchId());
        if (buch == null) {
            throw new IllegalStateException("Die Feed-Daten konnten nicht vollstaendig zugeordnet werden.");
        }
        return new BookInfo(buch.getId(), buch.getTitel(), buch.getIsbn(), buch.getCoverUrl());
    }
}