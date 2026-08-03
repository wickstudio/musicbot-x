package studio.wick.musicbotx.settings;

public final class GuildSettings {
    private long textChannelId;
    private long voiceChannelId;
    private long djRoleId;
    private int volume;
    private LoopMode loopMode;
    private FilterPreset filterPreset;

    public GuildSettings(int defaultVolume) {
        this(0, 0, 0, defaultVolume, LoopMode.OFF, FilterPreset.OFF);
    }

    public GuildSettings(long textChannelId, long voiceChannelId, long djRoleId, int volume, LoopMode loopMode,
                         FilterPreset filterPreset) {
        this.textChannelId = textChannelId;
        this.voiceChannelId = voiceChannelId;
        this.djRoleId = djRoleId;
        this.volume = volume;
        this.loopMode = loopMode == null ? LoopMode.OFF : loopMode;
        this.filterPreset = filterPreset == null ? FilterPreset.OFF : filterPreset;
    }

    public synchronized long textChannelId() {
        return textChannelId;
    }

    public synchronized long voiceChannelId() {
        return voiceChannelId;
    }

    public synchronized long djRoleId() {
        return djRoleId;
    }

    public synchronized int volume() {
        return volume;
    }

    public synchronized LoopMode loopMode() {
        return loopMode;
    }

    public synchronized FilterPreset filterPreset() {
        return filterPreset;
    }

    public synchronized void textChannelId(long textChannelId) {
        this.textChannelId = textChannelId;
    }

    public synchronized void voiceChannelId(long voiceChannelId) {
        this.voiceChannelId = voiceChannelId;
    }

    public synchronized void djRoleId(long djRoleId) {
        this.djRoleId = djRoleId;
    }

    public synchronized void volume(int volume) {
        this.volume = Math.max(0, Math.min(150, volume));
    }

    public synchronized int adjustVolume(int change) {
        volume = Math.max(0, Math.min(150, volume + change));
        return volume;
    }

    public synchronized void loopMode(LoopMode loopMode) {
        this.loopMode = loopMode == null ? LoopMode.OFF : loopMode;
    }

    public synchronized void filterPreset(FilterPreset filterPreset) {
        this.filterPreset = filterPreset == null ? FilterPreset.OFF : filterPreset;
    }
}
