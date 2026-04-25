package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import studio.wick.musicbotx.settings.LoopMode;

public final class GuildMusicManager {
    private final AudioPlayer player;
    private final TrackScheduler scheduler;
    private final AudioPlayerSendHandler sendHandler;

    public GuildMusicManager(AudioPlayerManager manager, int volume, LoopMode loopMode) {
        this.player = manager.createPlayer();
        this.player.setVolume(volume);
        this.scheduler = new TrackScheduler(player);
        this.scheduler.setLoopMode(loopMode);
        this.player.addListener(scheduler);
        this.sendHandler = new AudioPlayerSendHandler(player);
    }

    public AudioPlayer player() {
        return player;
    }

    public TrackScheduler scheduler() {
        return scheduler;
    }

    public AudioPlayerSendHandler sendHandler() {
        return sendHandler;
    }
}
