package com.softwareprojekt.gruppe8.bewertung.service;

import org.springframework.stereotype.Service;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

/**
 * Verwaltet die Likes von Kommentaren: Angemeldete Nutzer können einen sichtbaren
 * Kommentar liken, den Like wieder entfernen und die Anzahl der Likes abfragen.
 *
 * @author Moritz Rohla
 */

@Service
public class CommentLikeService {

    private final CommentLikeRepository commentLikeRepository;
    private final AuthenticatedUser authenticatedUser;
    private final CommentRepository commentRepository;

    public CommentLikeService(CommentLikeRepository commentLikeRepository,
                              AuthenticatedUser authenticatedUser,
                              CommentRepository commentRepository) {
        this.commentLikeRepository = commentLikeRepository;
        this.authenticatedUser = authenticatedUser;
        this.commentRepository = commentRepository;
    }

    @Transactional
    public CommentLike likeComment(Long commentId) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }

        Comment comment = commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));

        if (comment.getStatus() != Comment.Status.VISIBLE) {
            throw new IllegalArgumentException("Nur sichtbare Kommentare können geliked werden");
        }

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(currentUser.getId(), commentId);

        if (existingLike.isPresent()) {
            return existingLike.get();
        }

        CommentLike like = new CommentLike();
        like.setUser(currentUser);
        like.setComment(comment);

        return commentLikeRepository.save(like);
    }

    @Transactional
    public void unlikeComment(Long commentId) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }

        commentRepository.findByIdForUpdate(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(currentUser.getId(), commentId);

        existingLike.ifPresent(commentLikeRepository::delete);
    }

    @Transactional(readOnly = true)
    public long getLikeCount(Long commentId) {
        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID fehlt");
        }
        return commentLikeRepository.countLikesByCommentId(commentId);
    }
}