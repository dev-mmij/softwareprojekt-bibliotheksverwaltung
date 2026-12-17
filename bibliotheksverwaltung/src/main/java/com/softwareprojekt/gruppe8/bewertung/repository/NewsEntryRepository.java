package com.softwareprojekt.gruppe8.bewertung.repository;

import com.softwareprojekt.gruppe8.bewertung.entity.NewsEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;

/**
 * Greift auf die Ankündigungen zu und lädt sie mit Autor und Zeitangaben seitenweise
 * für die Verwaltungsoberfläche, die neuesten zuerst.
 *
 * @author Moritz Rohla
 */
public interface NewsEntryRepository extends JpaRepository<NewsEntry, Long> {

    interface NewsEntryRow {
        Long getId();
        Integer getVersion();
        String getTitle();
        String getText();
        Long getAuthorId();
        Instant getCreatedAt();
        Instant getUpdatedAt();
    }

    @Query(
            value = """
                    SELECT n.id AS "id",
                           n.version AS "version",
                           n.titel AS "title",
                           n.inhalt AS "text",
                           n.erstellt_von_id AS "authorId",
                           n.erstellt_am AS "createdAt",
                           n.geaendert_am AS "updatedAt"
                    FROM ankuendigung n
                    ORDER BY n.erstellt_am DESC, n.id DESC
                    """,
            countQuery = "SELECT COUNT(*) FROM ankuendigung",
            nativeQuery = true
    )
    Page<NewsEntryRow> findForAdministration(Pageable pageable);

    @Modifying
    @Query("DELETE FROM NewsEntry n WHERE n.author.id = :userId")
    void loescheAlleVonNutzer(@Param("userId") Long userId);
}
