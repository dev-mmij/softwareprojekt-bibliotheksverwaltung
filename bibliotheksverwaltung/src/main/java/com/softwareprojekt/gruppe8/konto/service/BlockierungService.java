package com.softwareprojekt.gruppe8.konto.service;

import com.softwareprojekt.gruppe8.konto.entity.Blockierung;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.konto.repository.BlockierungRepository;
import com.softwareprojekt.gruppe8.konto.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BlockierungService {

    private final BlockierungRepository blockierungRepository;
    private final UserRepository userRepository;

    public BlockierungService(
            BlockierungRepository blockierungRepository,
            UserRepository userRepository
    ) {
        this.blockierungRepository = blockierungRepository;
        this.userRepository = userRepository;
    }

    public void blockiere(Long blockierenderId, Long blockierterId) {
        if (blockierenderId == null || blockierterId == null) {
            throw new IllegalArgumentException("Benutzer fehlt.");
        }

        if (blockierenderId.equals(blockierterId)) {
            throw new IllegalArgumentException(
                    "Du kannst dich nicht selbst blockieren."
            );
        }

        User blockierender = findeUser(blockierenderId);
        User blockierter = findeUser(blockierterId);

        if (!blockierungRepository.existsByBlockierenderAndBlockierter(
                blockierender,
                blockierter
        )) {
            blockierungRepository.save(
                    new Blockierung(blockierender, blockierter)
            );
        }
    }

    public void blockierungAufheben(Long blockierenderId, Long blockierterId) {
        if (blockierenderId == null || blockierterId == null) {
            throw new IllegalArgumentException("Benutzer fehlt.");
        }

        User blockierender = findeUser(blockierenderId);
        User blockierter = findeUser(blockierterId);

        // Nur der Nutzer, der die Blockierung gesetzt hat, kann sie aufheben.
        blockierungRepository.deleteByBlockierenderAndBlockierter(
                blockierender,
                blockierter
        );
    }

    @Transactional(readOnly = true)
    public boolean blockiertEinerVonBeiden(Long userId1, Long userId2) {
        if (userId1 == null || userId2 == null) {
            throw new IllegalArgumentException("Benutzer fehlt.");
        }

        User user1 = findeUser(userId1);
        User user2 = findeUser(userId2);

        return blockierungRepository
                .existsByBlockierenderAndBlockierterOrBlockierenderAndBlockierter(
                        user1, user2,
                        user2, user1
                );
    }

    @Transactional(readOnly = true)
    public boolean hatSelbstBlockiert(Long blockierenderId, Long blockierterId) {
        if (blockierenderId == null || blockierterId == null) {
            throw new IllegalArgumentException("Benutzer fehlt.");
        }

        return blockierungRepository.existsByBlockierenderAndBlockierter(
                findeUser(blockierenderId),
                findeUser(blockierterId)
        );
    }

    private User findeUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Benutzer nicht gefunden."));
    }
}