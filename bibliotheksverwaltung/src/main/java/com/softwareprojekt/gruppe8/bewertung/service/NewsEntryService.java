package com.softwareprojekt.gruppe8.bewertung.service;

import com.softwareprojekt.gruppe8.bewertung.dto.NewsEntryDto;
import com.softwareprojekt.gruppe8.bewertung.entity.NewsEntry;
import com.softwareprojekt.gruppe8.bewertung.repository.NewsEntryRepository;
import com.softwareprojekt.gruppe8.konto.entity.RoleType;
import com.softwareprojekt.gruppe8.konto.entity.User;
import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Verwaltet die Ankündigungen: Administratoren können Ankündigungen erstellen, ändern,
 * löschen und seitenweise abrufen. Änderungen werden über eine Versionsprüfung abgesichert.
 *
 * @author Moritz Rohla
 */

@Service
public class NewsEntryService {

    private final NewsEntryRepository newsEntryRepository;
    private final AuthenticatedUser authenticatedUser;

    public NewsEntryService(NewsEntryRepository newsEntryRepository,
                            AuthenticatedUser authenticatedUser) {
        this.newsEntryRepository = newsEntryRepository;
        this.authenticatedUser = authenticatedUser;
    }

    @Transactional
    public NewsEntryDto createNewsEntry(String title, String text) {
        User admin = requireAdmin();
        NewsEntry entry = new NewsEntry();
        entry.setTitle(title);
        entry.setText(text);
        entry.setAuthor(admin);
        return toDto(newsEntryRepository.saveAndFlush(entry));
    }

    @Transactional
    public NewsEntryDto updateNewsEntry(Long id, int expectedVersion, String title, String text) {
        requireAdmin();
        NewsEntry entry = findEntry(id);
        checkVersion(entry, expectedVersion);
        entry.setTitle(title);
        entry.setText(text);
        return toDto(newsEntryRepository.saveAndFlush(entry));
    }

    @Transactional
    public void deleteNewsEntry(Long id, int expectedVersion) {
        requireAdmin();
        NewsEntry entry = findEntry(id);
        checkVersion(entry, expectedVersion);
        newsEntryRepository.delete(entry);
        newsEntryRepository.flush();
    }

    @Transactional(readOnly = true)
    public Page<NewsEntryDto> getNewsEntries(int page, int pageSize) {
        requireAdmin();
        if (page < 0) {
            throw new IllegalArgumentException("Die Seitennummer darf nicht negativ sein.");
        }
        if (pageSize < 1 || pageSize > 50) {
            throw new IllegalArgumentException("Die Seitengröße muss zwischen 1 und 50 liegen.");
        }
        return newsEntryRepository.findForAdministration(PageRequest.of(page, pageSize))
                .map(row -> new NewsEntryDto(
                        row.getId(), row.getVersion(), row.getTitle(), row.getText(),
                        row.getAuthorName(), row.getCreatedAt(), row.getUpdatedAt()
                ));
    }

    private User requireAdmin() {
        User user = authenticatedUser.get()
                .orElseThrow(() -> new AccessDeniedException("Bitte zuerst anmelden."));
        if (user.getRolle() == null || user.getRolle().getName() != RoleType.ADMIN) {
            throw new AccessDeniedException("Nur Administratoren dürfen Ankündigungen verwalten.");
        }
        return user;
    }

    private NewsEntry findEntry(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Ankündigungs-ID fehlt.");
        }
        return newsEntryRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ankündigung nicht gefunden."));
    }

    private void checkVersion(NewsEntry entry, int expectedVersion) {
        if (entry.getVersion() != expectedVersion) {
            throw new OptimisticLockingFailureException(
                    "Die Ankündigung wurde inzwischen geändert. Bitte neu laden."
            );
        }
    }

    private NewsEntryDto toDto(NewsEntry entry) {
        return new NewsEntryDto(
                entry.getId(), entry.getVersion(), entry.getTitle(), entry.getText(),
                entry.getAuthor().getUsername(), entry.getCreatedAt(), entry.getUpdatedAt()
        );
    }
}
