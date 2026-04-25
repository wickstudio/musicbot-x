package studio.wick.musicbotx;

public record RuntimeStats(
        String status,
        String connectedAs,
        String uptime,
        int guilds,
        int activePlayers,
        int queuedTracks,
        int cachedSettings,
        String commandMode,
        String prefix,
        String autoJoin
) {
}
