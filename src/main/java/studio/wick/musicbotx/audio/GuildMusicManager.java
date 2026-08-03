package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import studio.wick.musicbotx.settings.FilterPreset;
import studio.wick.musicbotx.settings.LoopMode;

public final class GuildMusicManager {
    private final AudioPlayer player;
    private final TrackScheduler scheduler;
    private final AudioPlayerSendHandler sendHandler;
    private final AudioPlayerManager manager;
    private volatile FilterPreset filterPreset;

    public GuildMusicManager(AudioPlayerManager manager, int volume, LoopMode loopMode, FilterPreset filterPreset) {
        this.manager = manager;
        this.player = manager.createPlayer();
        this.player.setVolume(volume);
        this.scheduler = new TrackScheduler(player);
        this.scheduler.setLoopMode(loopMode);
        this.player.addListener(scheduler);
        this.sendHandler = new AudioPlayerSendHandler(player);
        applyFilterPreset(filterPreset);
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

    public FilterPreset filterPreset() {
        return filterPreset;
    }

    public void applyFilterPreset(FilterPreset filterPreset) {
        FilterPreset safePreset = filterPreset == null ? FilterPreset.OFF : filterPreset;
        player.setFilterFactory(AudioFilterPresets.create(safePreset, manager.getConfiguration()));
        this.filterPreset = safePreset;
    }
}
