package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.FeedActivityType;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.Actor;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.AnnouncementEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.BookInfo;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.CommentLikeEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto.RatingEntry;
import com.softwareprojekt.gruppe8.bewertung.dto.FeedEntryDto;
import com.softwareprojekt.gruppe8.bewertung.repository.FeedRepository.FeedActivityRow;
import com.softwareprojekt.gruppe8.bewertung.repository.FeedRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.entity.records.FreundAnzeige;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.konto.service.FreundschaftService;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Stellt den Newsfeed aus Aktivitäten der Freunde und anonymen Ankündigungen zusammen.
 *
 * @author Moritz Rohla
 */

@Service
public class FeedService {

    private final FeedRepository feedRepository;
    private final FreundschaftService freundschaftService;
    private final BuchRepository buchRepository;
    private final AuthenticatedUser authenticatedUser;
    private final UserRepository userRepository;

    public FeedService(FeedRepository feedRepository,
                       FreundschaftService freundschaftService,
                       BuchRepository buchRepository,
                       AuthenticatedUser authenticatedUser,
                       UserRepository userRepository) {
        this.feedRepository = feedRepository;
        this.freundschaftService = freundschaftService;
        this.buchRepository = buchRepository;
        this.authenticatedUser = authenticatedUser;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Page<FeedEntryDto> getFeed(int page, int pageSize) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);

        PageRequest pageable = PageRequest.of(page, pageSize);
        Map<Long, FreundAnzeige> freundeNachId = ladeFreunde(currentUser);
        Page<FeedActivityRow> aktivitaeten = freundeNachId.isEmpty()
                ? feedRepository.findAnnouncementsForFeed(pageable)
                : feedRepository.findFeedForFriends(freundeNachId.keySet(), pageable);

        List<FeedActivityRow> zeilen = aktivitaeten.getContent();
        Map<Long, Buch> buecherNachId = ladeBuecher(zeilen);
        Map<Long, String> namenNachId = ladeFehlendeNamen(zeilen, freundeNachId);
        return aktivitaeten.map(zeile -> erstelleDto(zeile, freundeNachId, buecherNachId, namenNachId));
    }

    private Map<Long, FreundAnzeige> ladeFreunde(User currentUser) {
        Map<Long, FreundAnzeige> freundeNachId = new HashMap<>();
        for (FreundAnzeige freund : freundschaftService.findeFreundeFuerAnzeige(currentUser)) {
            if (!currentUser.getId().equals(freund.userId())) {
                freundeNachId.put(freund.userId(), freund);
            }
        }
        return freundeNachId;
    }

    private Map<Long, Buch> ladeBuecher(List<FeedActivityRow> zeilen) {
        List<Long> buchIds = zeilen.stream()
                .map(FeedActivityRow::getBuchId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, Buch> buecherNachId = new HashMap<>();
        if (!buchIds.isEmpty()) {
            for (Buch buch : buchRepository.findAllById(buchIds)) {
                buecherNachId.put(buch.getId(), buch);
            }
        }

        return buecherNachId;
    }

    private Map<Long, String> ladeFehlendeNamen(List<FeedActivityRow> zeilen,
                                                Map<Long, FreundAnzeige> freundeNachId) {
        // Der Autor eines gelikten Kommentars muss nicht zum Freundeskreis gehören.
        Set<Long> gesuchteNamen = new HashSet<>();
        for (FeedActivityRow zeile : zeilen) {
            if (FeedActivityType.ANNOUNCEMENT.name().equals(zeile.getActivityType())) {
                continue;
            }
            if (zeile.getCommentAuthorId() != null) {
                gesuchteNamen.add(zeile.getCommentAuthorId());
            }
            FreundAnzeige freund = freundeNachId.get(zeile.getActorId());
            if (freund != null && (freund.anzeigename() == null || freund.anzeigename().isBlank())) {
                gesuchteNamen.add(freund.userId());
            }
        }
        return Anzeigename.fuerIds(userRepository, gesuchteNamen);
    }

    private FeedEntryDto erstelleDto(FeedActivityRow zeile,
                                     Map<Long, FreundAnzeige> freundeNachId,
                                     Map<Long, Buch> buecherNachId,
                                     Map<Long, String> namenNachId) {
        FeedActivityType type = FeedActivityType.valueOf(zeile.getActivityType());
        Long id = zeile.getActivityId();
        Instant zeit = zeile.getCreatedAt();

        return switch (type) {
            case ANNOUNCEMENT -> new AnnouncementEntry(id,
                    zeile.getAnnouncementTitle(), zeile.getAnnouncementText(), zeit);
            case RATING -> new RatingEntry(id,
                    erstelleAkteur(zeile, freundeNachId, namenNachId),
                    erstelleBuchinfo(zeile, buecherNachId),
                    zeile.getStars(), zeit);
            case COMMENT -> new CommentEntry(id,
                    erstelleAkteur(zeile, freundeNachId, namenNachId),
                    erstelleBuchinfo(zeile, buecherNachId),
                    zeile.getCommentText(), zeit);
            case COMMENT_LIKE -> new CommentLikeEntry(id,
                    erstelleAkteur(zeile, freundeNachId, namenNachId),
                    erstelleBuchinfo(zeile, buecherNachId),
                    zeile.getCommentText(),
                    namenNachId.getOrDefault(zeile.getCommentAuthorId(), Anzeigename.UNBEKANNT), zeit);
        };
    }

    private Actor erstelleAkteur(FeedActivityRow zeile,
                                 Map<Long, FreundAnzeige> freundeNachId,
                                 Map<Long, String> namenNachId) {
        FreundAnzeige freund = freundeNachId.get(zeile.getActorId());
        if (freund == null) {
            throw new IllegalStateException("Die Feed-Daten konnten nicht vollständig zugeordnet werden.");
        }
        String name = freund.anzeigename();
        if (name == null || name.isBlank()) {
            name = namenNachId.getOrDefault(freund.userId(), Anzeigename.UNBEKANNT);
        }
        return new Actor(freund.userId(), name, freund.profilbild());
    }

    private BookInfo erstelleBuchinfo(FeedActivityRow zeile,
                                      Map<Long, Buch> buecherNachId) {
        Buch buch = buecherNachId.get(zeile.getBuchId());
        if (buch == null) {
            throw new IllegalStateException("Die Feed-Daten konnten nicht vollständig zugeordnet werden.");
        }
        return new BookInfo(buch.getId(), buch.getTitel(), buch.getIsbn(), buch.getCoverUrl());
    }
}