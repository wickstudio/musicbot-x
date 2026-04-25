package studio.wick.musicbotx.discord;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.User;

public final class SearchSessionStore {
    private final Map<String, SearchSession> sessions = new ConcurrentHashMap<>();

    public String create(Guild guild, User user, List<AudioTrack> tracks, int ttlSeconds) {
        cleanup();
        String id = UUID.randomUUID().toString().substring(0, 8);
        int ttl = ttlSeconds <= 0 ? 300 : ttlSeconds;
        sessions.put(id, new SearchSession(guild.getIdLong(), user.getIdLong(), tracks,
                Instant.now().plusSeconds(Math.max(30, ttl))));
        return id;
    }

    public Optional<SearchSession> get(String id) {
        SearchSession session = sessions.get(id);
        if (session == null || session.expiresAt().isBefore(Instant.now())) {
            sessions.remove(id);
            return Optional.empty();
        }
        return Optional.of(session);
    }

    public void remove(String id) {
        sessions.remove(id);
    }

    private void cleanup() {
        Instant now = Instant.now();
        sessions.entrySet().removeIf(entry -> entry.getValue().expiresAt().isBefore(now));
    }

    public record SearchSession(long guildId, long userId, List<AudioTrack> tracks, Instant expiresAt) {
    }
}
