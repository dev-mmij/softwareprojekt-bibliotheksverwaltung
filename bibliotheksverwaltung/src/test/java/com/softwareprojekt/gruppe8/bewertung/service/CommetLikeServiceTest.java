package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.entity.CommentLike;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prüft {@link CommentLikeService}: Liken, Like entfernen und Fehlerfälle.
 *
 * @author Moritz Rohla
 */
@ExtendWith(MockitoExtension.class)
class CommentLikeServiceTest {

    @Mock
    private CommentLikeRepository commentLikeRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private AuthenticatedUser authenticatedUser;
    @Mock
    private User currentUser;

    private CommentLikeService service;

    @BeforeEach
    void setUp() {
        service = new CommentLikeService(commentLikeRepository, authenticatedUser, commentRepository);
    }

    private void angemeldet() {
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
    }

    @Test
    void likeComment_neuerLike_wirdGespeichert() {
        angemeldet();
        when(currentUser.getId()).thenReturn(1L);
        Comment comment = new Comment();
        when(commentRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(comment));
        when(commentLikeRepository.findLike(1L, 10L)).thenReturn(Optional.empty());
        when(commentLikeRepository.save(any(CommentLike.class))).thenAnswer(a -> a.getArgument(0));

        CommentLike like = service.likeComment(10L);

        assertSame(currentUser, like.getUser());
        assertSame(comment, like.getComment());
    }

    @Test
    void likeComment_bereitsGeliked_gibtBestehendenLikeZurueck() {
        angemeldet();
        when(currentUser.getId()).thenReturn(1L);
        when(commentRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(new Comment()));
        CommentLike bestehend = new CommentLike();
        when(commentLikeRepository.findLike(1L, 10L)).thenReturn(Optional.of(bestehend));

        CommentLike ergebnis = service.likeComment(10L);

        assertSame(bestehend, ergebnis);
        verify(commentLikeRepository, never()).save(any());
    }

    @Test
    void unlikeComment_vorhandenerLike_wirdGeloescht() {
        angemeldet();
        when(currentUser.getId()).thenReturn(1L);
        when(commentRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(new Comment()));
        CommentLike bestehend = new CommentLike();
        when(commentLikeRepository.findLike(1L, 10L)).thenReturn(Optional.of(bestehend));

        service.unlikeComment(10L);

        verify(commentLikeRepository).delete(bestehend);
    }

}