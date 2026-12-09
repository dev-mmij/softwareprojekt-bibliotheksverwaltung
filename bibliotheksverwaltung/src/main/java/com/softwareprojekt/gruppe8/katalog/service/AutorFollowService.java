package com.softwareprojekt.gruppe8.katalog.service;

import com.softwareprojekt.gruppe8.katalog.entity.Autor;
import com.softwareprojekt.gruppe8.katalog.entity.AutorFollow;
import com.softwareprojekt.gruppe8.katalog.entity.Buch;
import com.softwareprojekt.gruppe8.katalog.repository.AutorFollowRepository;
import com.softwareprojekt.gruppe8.katalog.repository.AutorRepository;
import com.softwareprojekt.gruppe8.katalog.repository.BuchRepository;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.Optional;

@Service
public class AutorFollowService {

    private final AutorRepository autorRepository;
    private final BuchRepository buchRepository;
    private final AutorFollowRepository autorFollowRepository;
    private final AuthenticatedUser authenticatedUser; // deinen bestehenden Import beibehalten

    public AutorFollowService(AutorRepository autorRepository,
                              BuchRepository buchRepository,
                              AutorFollowRepository autorFollowRepository,
                              AuthenticatedUser authenticatedUser) {
        this.autorRepository = autorRepository;
        this.buchRepository = buchRepository;
        this.autorFollowRepository = autorFollowRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional(readOnly = true)
    public Optional<Autor> findAutorById(Long autorId) {
        if (autorId == null) {
            return Optional.empty();
        }
        return autorRepository.findById(autorId);
    }

    @Transactional(readOnly = true)
    public List<Buch> findBuecherVonAutor(Long autorId) {
        return buchRepository.findAll().stream()
                .filter(buch -> buch.getAutoren() != null &&
                        buch.getAutoren().stream().anyMatch(a -> autorId.equals(a.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isFollowing(Long autorId) {
        return authenticatedUser.get()
                .map(user -> autorFollowRepository.existsByUserIdAndAutorId(user.getId(), autorId))
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public long getFollowerCount(Long autorId) {
        return autorFollowRepository.countByAutorId(autorId);
    }

    @Transactional
    public boolean toggleFollow(Long autorId) {
        var currentUser = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte melde dich an, um Autorinnen und Autoren zu folgen."));

        Long userId = currentUser.getId();

        if (autorFollowRepository.existsByUserIdAndAutorId(userId, autorId)) {
            autorFollowRepository.deleteByUserIdAndAutorId(userId, autorId);
            return false;
        } else {
            Autor autor = autorRepository.findById(autorId)
                    .orElseThrow(() -> new IllegalArgumentException("Autor nicht gefunden."));

            AutorFollow follow = new AutorFollow();
            follow.setUser(currentUser);
            follow.setAutor(autor);
            autorFollowRepository.save(follow);
            return true;
        }
    }

    @Transactional(readOnly = true)
    public Set<Long> ladeGefolgteAutorIds(Long userId) {
        if (userId == null) {
            return Set.of();
        }
        return autorFollowRepository.findAutorIdsByUserId(userId);
    }
}