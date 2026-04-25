package studio.wick.musicbotx.audio;

import java.time.Instant;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;

public record TrackRequest(long userId, String username, String query, Instant requestedAt) {
    public static TrackRequest from(Member member, String query) {
        User user = member == null ? null : member.getUser();
        return new TrackRequest(
                user == null ? 0L : user.getIdLong(),
                user == null ? "Autoplay" : user.getName(),
                query == null ? "" : query,
                Instant.now()
        );
    }

    public static TrackRequest system(String query) {
        return new TrackRequest(0L, "MusicBot X", query == null ? "" : query, Instant.now());
    }
}
