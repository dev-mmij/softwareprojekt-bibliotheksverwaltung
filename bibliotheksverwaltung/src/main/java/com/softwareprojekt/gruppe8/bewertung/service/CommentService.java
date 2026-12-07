package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.dto.CommentDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

/**
 * Verwaltet die Kommentare zu Büchern: Angemeldete Nutzer können Kommentare erstellen,
 * eigene Kommentare bearbeiten und löschen. Außerdem liefert sie sichtbare Kommentare
 * für die Anzeige.
 *
 * @author Moritz Rohla
 */

@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final AuthenticatedUser authenticatedUser;
    private final BuchRepository buchRepository;

    public CommentService(CommentRepository commentRepository,
                          CommentLikeRepository commentLikeRepository,
                          AuthenticatedUser authenticatedUser,
                          BuchRepository buchRepository) {
        this.commentRepository = commentRepository;
        this.commentLikeRepository = commentLikeRepository;
        this.authenticatedUser = authenticatedUser;
        this.buchRepository = buchRepository;
    }

    @Transactional
    public Comment createComment(Long buchId, String text) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt");
        }

        Buch buch = buchRepository.findById(buchId)
                .orElseThrow(() -> new IllegalArgumentException("Buch nicht gefunden."));

        Comment comment = new Comment();
        comment.setUser(currentUser);
        comment.setBuch(buch);
        comment.setText(text);

        return commentRepository.save(comment);
    }

    @Transactional(readOnly = true)
    public List<Comment> getVisibleCommentsForBook(Long buchId) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt");
        }
        return commentRepository.findVisibleByBuchId(buchId);
    }

    @Transactional(readOnly = true)
    public Page<CommentDto> getCommentsForDisplay(Long buchId, int page, int pageSize) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt");
        }
        if (page < 0) {
            throw new IllegalArgumentException("Die Seitennummer darf nicht negativ sein.");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new IllegalArgumentException("Die Seitengroesse muss zwischen 1 und 50 liegen.");
        }

        Long currentUserId = authenticatedUser.get().map(User::getId).orElse(null);

        return commentRepository.findVisibleForDisplay(
                buchId, currentUserId, PageRequest.of(page, pageSize)
        ).map(row -> new CommentDto(
                row.getCommentId(),
                row.getText(),
                row.getAuthorName(),
                row.getCreatedAt(),
                row.getLikeCount(),
                row.getLikedByCurrentUser(),
                row.getOwnComment()
        ));
    }

    @Transactional
    public Comment editComment(Long commentId, String text) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID fehlt");
        }

        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));

        if (!currentUser.getId().equals(comment.getUser().getId())) {
            throw new AccessDeniedException("Du darfst nur eigene Kommentare bearbeiten.");
        }

        comment.setText(text);
        return commentRepository.save(comment);
    }

    @Transactional
    public void deleteComment(Long commentId) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID fehlt");
        }

        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));

        if (!currentUser.getId().equals(comment.getUser().getId())) {
            throw new AccessDeniedException("Du darfst nur eigene Kommentare löschen.");
        }

        commentLikeRepository.deleteLikesByCommentId(commentId);
        commentRepository.delete(comment);
    }
}