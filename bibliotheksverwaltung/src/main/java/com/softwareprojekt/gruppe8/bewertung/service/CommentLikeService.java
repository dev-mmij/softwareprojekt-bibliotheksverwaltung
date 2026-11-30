package com.softwareprojekt.gruppe8.bewertung.service;

import org.springframework.stereotype.Service;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class CommentLikeService {

    private final CommentLikeRepository commentLikeRepository;
    private final AuthenticatedUser authenticatedUser;

    public CommentLikeService(CommentLikeRepository commentLikeRepository,
                              AuthenticatedUser authenticatedUser) {
        this.commentLikeRepository = commentLikeRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional
    public CommentLike likeComment(Comment comment) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (comment == null || comment.getId() == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }
        if (comment.getStatus() != Comment.Status.VISIBLE) {
            throw new IllegalArgumentException("Nur sichtbare Kommentare können geliked werden");
        }

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(currentUser.getId(), comment.getId());

        if (existingLike.isPresent()) {
            return existingLike.get();
        }

        CommentLike like = new CommentLike();
        like.setUser(currentUser);
        like.setComment(comment);

        return commentLikeRepository.save(like);
    }

    @Transactional
    public void unlikeComment(Comment comment) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (comment == null || comment.getId() == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(currentUser.getId(), comment.getId());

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
