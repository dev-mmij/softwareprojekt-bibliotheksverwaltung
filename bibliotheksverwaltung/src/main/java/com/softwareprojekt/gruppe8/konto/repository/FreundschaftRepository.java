package com.softwareprojekt.gruppe8.konto.repository;

import com.softwareprojekt.gruppe8.konto.entity.Freundschaft;
import com.softwareprojekt.gruppe8.konto.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Datenzugriff fuer Freundschaften.
 */
public interface FreundschaftRepository
        extends JpaRepository<Freundschaft, Long> {

    List<Freundschaft> findByNutzer1OrNutzer2(User nutzer1, User nutzer2);

    boolean existsByNutzer1AndNutzer2OrNutzer1AndNutzer2(
            User nutzer1A, User nutzer2A, User nutzer1B, User nutzer2B
    );

    /**
     * Antwortet auf die Frage "sind diese beiden befreundet?" als einzelne
     * EXISTS-Abfrage, statt alle Freundschaften eines Nutzers zu laden.
     */
    @Query("""
            select case when (count(f) > 0) then true else false end
            from Freundschaft f
            where (f.nutzer1.id = :userA and f.nutzer2.id = :userB)
               or (f.nutzer1.id = :userB and f.nutzer2.id = :userA)
            """)
    boolean sindBefreundet(
            @Param("userA") Long userA,
            @Param("userB") Long userB
    );

    /**
     * Alle Freundschaften des Nutzers, jeweils mit beiden Nutzern und deren
     * Profilen, in einer Abfrage. Dadurch entfaellt das Nachladen von Profil
     * und Gegenseite je Eintrag.
     *
     * <p>Die Abfrage vergleicht die Entitaeten, nicht ihre IDs: der
     * uebergebene Nutzer stammt aus dem Persistence Context, deshalb setzt
     * Hibernate den Parameter als Fremdschluessel ohne zusaetzliches SELECT.</p>
     *
     * <p>Beide Nutzerseiten brauchen {@code join fetch}, damit die Liste
     * danach ohne Transaktion auskommt. Das Profil haengt per
     * {@code left join fetch} daran, weil ein Nutzer kein Profil haben muss —
     * mit {@code join fetch} wuerden solche Freunde fehlen.</p>
     */
    @Query("""
            select f
            from Freundschaft f
            join fetch f.nutzer1 n1
            left join fetch n1.profil
            join fetch f.nutzer2 n2
            left join fetch n2.profil
            where n1 = :user or n2 = :user
            """)
    List<Freundschaft> findeMitProfil(@Param("user") User user);

    /**
     * Entfernt genau die Freundschaft zwischen diesen beiden Nutzern.
     *
     * <p>Die Paarung muss in beiden Richtungen geprueft werden: die
     * Freundschaft kann als (A,B) oder als (B,A) gespeichert sein. Eine
     * oder-Verknuepfung ueber beide Spalten -- wie in einer frueheren Fassung
     * -- loescht dagegen jede Freundschaft, an der einer der beiden
     * beteiligt ist.</p>
     *
     * @return 1, wenn die Freundschaft entfernt wurde, sonst 0
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Freundschaft f
            where (f.nutzer1.id = :userA and f.nutzer2.id = :userB)
               or (f.nutzer1.id = :userB and f.nutzer2.id = :userA)
            """)
    int loescheFreundschaft(
            @Param("userA") Long userA,
            @Param("userB") Long userB
    );

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            delete from Freundschaft f
            where f.nutzer1.id = :userId or f.nutzer2.id = :userId
            """)
    int loescheAlleVonNutzer(@Param("userId") Long userId);
}