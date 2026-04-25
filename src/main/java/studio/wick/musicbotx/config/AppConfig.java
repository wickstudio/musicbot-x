package studio.wick.musicbotx.config;

import java.awt.Color;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public record AppConfig(
        Discord discord,
        Bot bot,
        Commands commands,
        Voice voice,
        Dashboard dashboard,
        Storage storage,
        Audio audio,
        Path configPath
) {
    public record Discord(
            String token,
            List<Long> ownerIds,
            List<Long> commandGuildIds,
            String onlineStatus,
            Activity activity
    ) {
    }

    public record Activity(String type, String text) {
    }

    public record Bot(
            String brandName,
            String version,
            String language,
            Color embedColor,
            String supportServer,
            String github,
            int defaultVolume,
            long maxTrackSeconds,
            int maxPlaylistTracks,
            boolean stayInChannel
    ) {
    }

    public record Commands(
            String mode,
            String prefix,
            boolean mentionPrefix,
            boolean autoRegisterSlashCommands,
            int componentTimeoutSeconds,
            Map<String, List<String>> aliases
    ) {
        public boolean slashEnabled() {
            return !"PREFIX".equalsIgnoreCase(mode);
        }

        public boolean prefixEnabled() {
            return !"SLASH".equalsIgnoreCase(mode);
        }
    }

    public record Voice(
            boolean autoJoinEnabled,
            long autoJoinChannelId,
            boolean stayConnected
    ) {
    }

    public record Dashboard(boolean enabled, String title, int refreshSeconds) {
    }

    public record Storage(Path guildSettings) {
    }

    public record Audio(
            int youtubePlaylistPages,
            int searchResults,
            boolean localFilesEnabled,
            boolean spotifyUrlsEnabled,
            int spotifyResolveTimeoutSeconds,
            Sources sources
    ) {
    }

    public record Sources(
            boolean youtube,
            boolean soundcloud,
            boolean bandcamp,
            boolean vimeo,
            boolean twitch,
            boolean http
    ) {
    }
}
