package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CommentService {
    private final CommentRepository commentRepository;

    public CommentService(CommentRepository commentRepository) {
        this.commentRepository = commentRepository;
    }

    @Transactional
    public Comment createComment(User user, Buch buch, String text) {
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("Nutzer-ID nicht vorhanden");
        }
        if (buch == null || buch.getId() == null) {
            throw new IllegalArgumentException("Buch-ID nicht vorhanden");
        }

        Comment comment = new Comment();
        comment.setUser(user);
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
}