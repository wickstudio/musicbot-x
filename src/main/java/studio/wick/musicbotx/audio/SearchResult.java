package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import java.util.List;

public record SearchResult(boolean success, String message, List<AudioTrack> tracks) {
    public static SearchResult error(String message) {
        return new SearchResult(false, message, List.of());
    }
}
