package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.entity.Comment;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentLikeRepository;
import com.softwareprojekt.gruppe8.bewertung.repository.CommentRepository;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Prüft Anmeldung, Eigentümerprüfung und Fehlerfälle.
 *
 * @author Moritz Rohla
 */
@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private CommentRepository commentRepository;
    @Mock
    private CommentLikeRepository commentLikeRepository;
    @Mock
    private AuthenticatedUser authenticatedUser;
    @Mock
    private BuchRepository buchRepository;
    @Mock
    private User currentUser;

    private CommentService service;

    @BeforeEach
    void setUp() {
        service = new CommentService(commentRepository, commentLikeRepository,
                authenticatedUser, buchRepository, userRepository);
    }

    private void angemeldet() {
        when(authenticatedUser.get()).thenReturn(Optional.of(currentUser));
    }

    private Comment kommentarVon(User autor) {
        Comment comment = new Comment();
        comment.setUser(autor);
        comment.setText("alter Text");
        return comment;
    }

    @Test
    void createComment_ohneAnmeldung_wirftAccessDenied() {
        when(authenticatedUser.get()).thenReturn(Optional.empty());
        assertThrows(AccessDeniedException.class, () -> service.createComment(1L, "Hallo"));
    }

    @Test
    void createComment_gueltig_speichertKommentarMitNutzerUndBuch() {
        angemeldet();
        Buch buch = mock(Buch.class);
        when(buchRepository.findById(5L)).thenReturn(Optional.of(buch));
        when(commentRepository.save(any(Comment.class))).thenAnswer(a -> a.getArgument(0));

        Comment ergebnis = service.createComment(5L, "Tolles Buch");

        assertEquals("Tolles Buch", ergebnis.getText());
        assertSame(currentUser, ergebnis.getUser());
        assertSame(buch, ergebnis.getBuch());
    }

    @Test
    void editComment_fremderKommentar_wirftAccessDenied() {
        angemeldet();
        when(currentUser.getId()).thenReturn(1L);
        User fremd = mock(User.class);
        when(fremd.getId()).thenReturn(2L);
        when(commentRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(kommentarVon(fremd)));

        assertThrows(AccessDeniedException.class, () -> service.editComment(10L, "neu"));
        verify(commentRepository, never()).save(any());
    }

    @Test
    void deleteComment_eigenerKommentar_loeschtZuerstLikesDannKommentar() {
        angemeldet();
        when(currentUser.getId()).thenReturn(1L);
        Comment comment = kommentarVon(currentUser);
        when(commentRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(comment));

        service.deleteComment(10L);

        InOrder reihenfolge = inOrder(commentLikeRepository, commentRepository);
        reihenfolge.verify(commentLikeRepository).deleteLikesByCommentId(10L);
        reihenfolge.verify(commentRepository).delete(comment);
    }

}