package com.softwareprojekt.gruppe8.bewertung.service;

import org.springframework.stereotype.Service;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class CommentLikeService {

    private final CommentLikeRepository commentLikeRepository;

    public CommentLikeService(CommentLikeRepository commentLikeRepository) {
        this.commentLikeRepository = commentLikeRepository;
    }

    @Transactional
    public CommentLike likeComment(User user, Comment comment) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Nutzer-ID ungültig");
        }
        if (comment == null || comment.getId() == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }
        if (comment.getStatus() != Comment.Status.VISIBLE) {
            throw new IllegalArgumentException("Nur sichtbare Kommentare können geliked werden");
        }

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(user.getId(), comment.getId());

        if (existingLike.isPresent()) {
            return existingLike.get();
        }

        CommentLike like = new CommentLike();
        like.setUser(user);
        like.setComment(comment);

        return commentLikeRepository.save(like);
    }

    @Transactional
    public void unlikeComment(User user, Comment comment) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Nutzer-ID ungültig");
        }
        if (comment == null || comment.getId() == null) {
            throw new IllegalArgumentException("Kommentar-ID ungültig");
        }

        Optional<CommentLike> existingLike =
                commentLikeRepository.findLike(user.getId(), comment.getId());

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
