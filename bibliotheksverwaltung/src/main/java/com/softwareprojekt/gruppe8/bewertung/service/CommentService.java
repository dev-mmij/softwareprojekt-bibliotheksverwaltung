package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;

@Service
public class CommentService {
    private final CommentRepository commentRepository;
    private final AuthenticatedUser authenticatedUser;

    public CommentService(CommentRepository commentRepository,
                          AuthenticatedUser authenticatedUser) {
        this.commentRepository = commentRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional
    public Comment createComment(Buch buch, String text) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));
        if (buch == null || buch.getId() == null) {
            throw new IllegalArgumentException("Buch-ID nicht vorhanden");
        }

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

    @Transactional
    public Comment editComment(Long commentId, String text) {
        User currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));

        if (commentId == null) {
            throw new IllegalArgumentException("Kommentar-ID fehlt");
        }

        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("Kommentar nicht gefunden."));

        if (!currentUser.getId().equals(comment.getUser().getId())) {
            throw new AccessDeniedException("Du darfst nur eigene Kommentare bearbeiten.");
        }

        comment.setText(text);
        return commentRepository.save(comment);
    }
}