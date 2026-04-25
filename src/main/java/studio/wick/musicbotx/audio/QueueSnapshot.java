package studio.wick.musicbotx.audio;

import java.util.List;
import studio.wick.musicbotx.settings.LoopMode;

public record QueueSnapshot(
        QueuedTrack nowPlaying,
        List<QueuedTrack> upcoming,
        LoopMode loopMode,
        int volume,
        boolean paused
) {
    public int size() {
        return upcoming.size();
    }
}
