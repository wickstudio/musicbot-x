package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;

public record QueuedTrack(AudioTrack track, TrackRequest request) {
    public String title() {
        return track.getInfo().title;
    }

    public String uri() {
        return track.getInfo().uri;
    }
}
