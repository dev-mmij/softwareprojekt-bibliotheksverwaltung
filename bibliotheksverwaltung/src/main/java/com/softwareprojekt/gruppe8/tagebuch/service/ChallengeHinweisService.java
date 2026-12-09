//@author Daniil Ovetckii

package com.softwareprojekt.gruppe8.tagebuch.service;

import com.softwareprojekt.gruppe8.security.AuthenticatedUser;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

@Service
public class ChallengeHinweisService {
    // Dieselben Sichtbarkeitsregeln wie bei der aktiven Challenge-Liste.
    private static final String OFFIZIELL = """
            from lesechallenge c
            where c.aktiv = true and c.geloescht = false and c.enddatum >= :heute
              and not exists (select 1 from challenge_teilnahme t
                  where t.challenge_id = c.id and t.benutzer_id = :id and t.status = 'ABGESCHLOSSEN')
            """;
    // Nur offene Einladungen des angemeldeten Benutzers, niemals fremde Challenges.
    private static final String FREUNDE = """
            from freunde_challenge c join freunde_challenge_teilnahme t on t.challenge_id = c.id
            where t.benutzer_id = :id and t.status = 'EINGELADEN'
              and c.beendet = false and c.enddatum >= :heute
            """;
    private static final String UNGESEHEN = """
              and not exists (select 1 from challenge_gesehen g
                  where g.benutzer_id = :id and g.art = :art and g.challenge_id = c.id)
            """;
    private final NamedParameterJdbcTemplate jdbc;
    private final AuthenticatedUser authenticatedUser;

    public ChallengeHinweisService(NamedParameterJdbcTemplate jdbc, AuthenticatedUser authenticatedUser) {
        this.jdbc = jdbc;
        this.authenticatedUser = authenticatedUser;
    }

    public record Anzahl(long offiziell, long freunde) {
        public long gesamt() { return offiziell + freunde; }
    }

    // Ermittelt die Identität serverseitig; für Gäste gibt es keine Hinweise.
    @Transactional(readOnly = true)
    public Anzahl zaehle() {
        var user = authenticatedUser.get().orElse(null);
        if (user == null) return new Anzahl(0, 0);
        String sql = "select (select count(*) " + OFFIZIELL + UNGESEHEN.replace(":art", "'ADMIN'")
                + "), (select count(*) " + FREUNDE + UNGESEHEN.replace(":art", "'FREUNDE'") + ")";
        return jdbc.queryForObject(sql, Map.of("id", user.getId(), "heute", LocalDate.now()),
                (rs, row) -> new Anzahl(rs.getLong(1), rs.getLong(2)));
    }

    // Markiert nur die tatsächlich angezeigten offiziellen Challenges.
    @Transactional
    public void offiziellGesehen(Long id, Collection<Long> challengeIds) {
        markiere(id, challengeIds, "ADMIN", OFFIZIELL);
    }

    // Markiert nur die tatsächlich angezeigten Einladungen; der Teilnahmestatus bleibt unverändert.
    @Transactional
    public void freundeGesehen(Long id, Collection<Long> challengeIds) {
        markiere(id, challengeIds, "FREUNDE", FREUNDE);
    }

    // Wiederholte oder parallele Aufrufe erzeugen keine Duplikate.
    private void markiere(Long id, Collection<Long> challengeIds, String art, String quelle) {
        var user = authenticatedUser.get().orElseThrow(() -> new AccessDeniedException("Bitte melde dich an."));
        if (!Objects.equals(id, user.getId())) throw new AccessDeniedException("Benutzer gewechselt.");
        if (challengeIds.isEmpty()) return;
        jdbc.update("insert into challenge_gesehen (benutzer_id, art, challenge_id, gesehen_am) "
                        + "select :id, :art, c.id, localtimestamp " + quelle + " and c.id in (:ids) "
                        + UNGESEHEN + " on conflict (benutzer_id, art, challenge_id) do nothing",
                Map.of("id", id, "art", art, "heute", LocalDate.now(), "ids", challengeIds));
    }
}
