package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.CommentDto;
import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository.CommentDisplayRow;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Lädt sichtbare Buchkommentare und ermöglicht angemeldeten Nutzern,
 * eigene Kommentare zu erstellen, zu bearbeiten und zu löschen.
 *
 * @author Moritz Rohla
 */

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final CommentLikeRepository commentLikeRepository;
    private final AuthenticatedUser authenticatedUser;
    private final BuchRepository buchRepository;
    private final UserRepository userRepository;

    public CommentService(CommentRepository commentRepository,
                          CommentLikeRepository commentLikeRepository,
                          AuthenticatedUser authenticatedUser,
                          BuchRepository buchRepository,
                          UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.commentLikeRepository = commentLikeRepository;
        this.authenticatedUser = authenticatedUser;
        this.buchRepository = buchRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public Comment createComment(Long buchId, String text) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);
        pruefeBuchId(buchId);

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
        pruefeBuchId(buchId);
        return commentRepository.findVisibleByBuchId(buchId);
    }

    @Transactional(readOnly = true)
    public Page<CommentDto> getCommentsForDisplay(Long buchId, int page, int pageSize) {
        pruefeBuchId(buchId);

        // Kommentare können auch ohne Anmeldung gelesen werden.
        Long currentUserId = authenticatedUser.get().map(User::getId).orElse(null);

        Page<CommentDisplayRow> seite = commentRepository.findVisibleForDisplay(
                buchId, currentUserId, PageRequest.of(page, pageSize));
        Map<Long, String> namen = Anzeigename.fuerIds(userRepository,
                seite.getContent().stream().map(CommentDisplayRow::getAuthorId).toList());

        return seite.map(row -> new CommentDto(
                row.getCommentId(),
                row.getText(),
                namen.getOrDefault(row.getAuthorId(), Anzeigename.UNBEKANNT),
                row.getCreatedAt(),
                row.getLikeCount(),
                row.getLikedByCurrentUser(),
                row.getOwnComment()
        ));
    }

    @Transactional
    public Comment editComment(Long commentId, String text) {
        Comment comment = ladeEigenenKommentar(commentId, "bearbeiten");
        comment.setText(text);
        return commentRepository.save(comment);
    }

    @Transactional
    public void deleteComment(Long commentId) {
        Comment comment = ladeEigenenKommentar(commentId, "löschen");
        commentLikeRepository.deleteLikesByCommentId(commentId);
        commentRepository.delete(comment);
    }

    private Comment ladeEigenenKommentar(Long commentId, String aktion) {
        User currentUser = Anmeldung.erforderlich(authenticatedUser);
        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID fehlt");
        }

        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));
        if (!currentUser.getId().equals(comment.getUser().getId())) {
            throw new AccessDeniedException("Du darfst nur eigene Kommentare " + aktion + ".");
        }
        return comment;
    }

    private static void pruefeBuchId(Long buchId) {
        if (buchId == null) {
            throw new IllegalArgumentException("Buch-ID fehlt");
        }
    }
}