package studio.wick.musicbotx.audio;

import com.sedmelluq.discord.lavaplayer.container.MediaContainerRegistry;
import com.sedmelluq.discord.lavaplayer.player.AudioLoadResultHandler;
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManagers;
import com.sedmelluq.discord.lavaplayer.source.bandcamp.BandcampAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.source.http.HttpAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.source.soundcloud.SoundCloudAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.source.twitch.TwitchStreamAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.source.vimeo.VimeoAudioSourceManager;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioPlaylist;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import dev.lavalink.youtube.YoutubeAudioSourceManager;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.config.AppConfig;
import studio.wick.musicbotx.i18n.I18n;
import studio.wick.musicbotx.settings.GuildSettings;
import studio.wick.musicbotx.settings.SettingsStore;

public final class MusicService {
    private static final Logger log = LoggerFactory.getLogger(MusicService.class);

    private final AppConfig config;
    private final SettingsStore settingsStore;
    private final I18n i18n;
    private final DefaultAudioPlayerManager playerManager = new DefaultAudioPlayerManager();
    private final Map<Long, GuildMusicManager> managers = new ConcurrentHashMap<>();

    public MusicService(AppConfig config, SettingsStore settingsStore, I18n i18n) {
        this.config = config;
        this.settingsStore = settingsStore;
        this.i18n = i18n;
        configureSources();
    }

    public GuildMusicManager get(Guild guild) {
        GuildSettings settings = settingsStore.get(guild.getIdLong());
        GuildMusicManager manager = managers.computeIfAbsent(guild.getIdLong(), ignored ->
                new GuildMusicManager(playerManager, settings.volume(), settings.loopMode()));
        guild.getAudioManager().setSendingHandler(manager.sendHandler());
        return manager;
    }

    public void loadAndQueue(Guild guild, Member member, String query, boolean front, Consumer<LoadReport> callback) {
        Identifier identifier = resolveIdentifier(query);
        if (!identifier.success()) {
            emit(callback, LoadReport.error(identifier.error()));
            return;
        }
        TrackRequest request = TrackRequest.from(member, query);
        GuildMusicManager musicManager = get(guild);

        playerManager.loadItemOrdered(guild.getIdLong(), identifier.value(), new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                if (tooLong(track)) {
                    emit(callback, LoadReport.error(i18n.text("music.track_too_long")));
                    return;
                }
                int position = musicManager.scheduler().queue(track, request, front);
                emit(callback, new LoadReport(true, track.getInfo().title, track.getInfo().uri, position < 0
                        ? i18n.text("music.started_playback")
                        : i18n.text("music.queued_position", position + 1), 1, 0, position < 0));
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                if (playlist.isSearchResult()) {
                    if (playlist.getTracks().isEmpty()) {
                        emit(callback, LoadReport.error(i18n.text("music.no_search_results")));
                        return;
                    }
                    trackLoaded(playlist.getTracks().get(0));
                    return;
                }

                List<AudioTrack> tracks = selectedOrPlaylistTracks(playlist);
                int loaded = 0;
                int skipped = 0;
                boolean started = false;
                int max = config.bot().maxPlaylistTracks();
                for (AudioTrack track : tracks) {
                    if (loaded >= max) {
                        skipped += tracks.size() - loaded;
                        break;
                    }
                    if (tooLong(track)) {
                        skipped++;
                        continue;
                    }
                    int position = musicManager.scheduler().queue(track, request, front && loaded == 0);
                    started = started || position < 0;
                    loaded++;
                }
                if (loaded == 0) {
                    emit(callback, LoadReport.error(i18n.text("music.no_playable_playlist_tracks")));
                    return;
                }
                String name = playlist.getName() == null ? i18n.text("music.playlist") : playlist.getName();
                String uri = playlist.getSelectedTrack() == null ? null : playlist.getSelectedTrack().getInfo().uri;
                emit(callback, new LoadReport(true, name, uri, i18n.text("music.loaded_tracks", loaded), loaded, skipped, started));
            }

            @Override
            public void noMatches() {
                emit(callback, LoadReport.error(i18n.text("music.no_matches")));
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                emit(callback, LoadReport.error(exception.severity == FriendlyException.Severity.COMMON
                        ? exception.getMessage()
                        : i18n.text("music.lavaplayer_load_failed")));
            }
        });
    }

    public void search(Guild guild, String source, String query, Consumer<SearchResult> callback) {
        String prefix = "soundcloud".equalsIgnoreCase(source) ? "scsearch:" : "ytsearch:";
        playerManager.loadItemOrdered(guild.getIdLong(), prefix + query, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                emitSearch(callback, new SearchResult(true, i18n.text("music.one_result_found"), List.of(track)));
            }

            @Override
            public void playlistLoaded(AudioPlaylist playlist) {
                List<AudioTrack> tracks = playlist.getTracks().stream()
                        .filter(track -> !tooLong(track))
                        .limit(config.audio().searchResults())
                        .toList();
                if (tracks.isEmpty()) {
                    emitSearch(callback, SearchResult.error(i18n.text("music.no_playable_results")));
                    return;
                }
                emitSearch(callback, new SearchResult(true, i18n.text("music.select_result"), tracks));
            }

            @Override
            public void noMatches() {
                emitSearch(callback, SearchResult.error(i18n.text("music.no_results")));
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                emitSearch(callback, SearchResult.error(exception.getMessage()));
            }
        });
    }

    public LoadReport queueTrack(Guild guild, Member member, AudioTrack track, String query, boolean front) {
        if (tooLong(track)) {
            return LoadReport.error(i18n.text("music.track_too_long"));
        }
        GuildMusicManager manager = get(guild);
        int position = manager.scheduler().queue(track, TrackRequest.from(member, query), front);
        return new LoadReport(true, track.getInfo().title, track.getInfo().uri, position < 0
                ? i18n.text("music.started_playback")
                : i18n.text("music.queued_position", position + 1), 1, 0, position < 0);
    }

    public QueueSnapshot snapshot(Guild guild) {
        GuildMusicManager manager = get(guild);
        return manager.scheduler().snapshot(manager.player().getVolume());
    }

    public int activePlayers() {
        return (int) managers.values().stream().filter(manager -> manager.player().getPlayingTrack() != null).count();
    }

    public int queuedTracks() {
        return managers.values().stream().mapToInt(manager -> manager.scheduler().drainCopy().size()).sum();
    }

    public void stopAll() {
        managers.values().forEach(manager -> manager.scheduler().stop());
    }

    public void destroyAll() {
        managers.values().forEach(manager -> {
            manager.scheduler().stop();
            manager.player().destroy();
        });
        playerManager.shutdown();
    }

    private void configureSources() {
        AppConfig.Sources sources = config.audio().sources();
        if (sources.youtube()) {
            YoutubeAudioSourceManager youtube = new YoutubeAudioSourceManager(true);
            youtube.setPlaylistPageCount(config.audio().youtubePlaylistPages());
            playerManager.registerSourceManager(youtube);
        }
        if (sources.soundcloud()) {
            playerManager.registerSourceManager(SoundCloudAudioSourceManager.createDefault());
        }
        if (sources.bandcamp()) {
            playerManager.registerSourceManager(new BandcampAudioSourceManager());
        }
        if (sources.vimeo()) {
            playerManager.registerSourceManager(new VimeoAudioSourceManager());
        }
        if (sources.twitch()) {
            playerManager.registerSourceManager(new TwitchStreamAudioSourceManager());
        }
        if (sources.http()) {
            playerManager.registerSourceManager(new HttpAudioSourceManager(MediaContainerRegistry.DEFAULT_REGISTRY));
        }
        if (config.audio().localFilesEnabled()) {
            AudioSourceManagers.registerLocalSource(playerManager);
        }
        log.info("Audio sources registered: YouTube={}, SoundCloud={}, Bandcamp={}, Vimeo={}, Twitch={}, HTTP={}, Local={}",
                sources.youtube(), sources.soundcloud(), sources.bandcamp(), sources.vimeo(), sources.twitch(), sources.http(),
                config.audio().localFilesEnabled());
    }

    private Identifier resolveIdentifier(String query) {
        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isBlank()) {
            return Identifier.error(i18n.text("music.empty_query"));
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (SpotifyUrlResolver.isSpotifyUrl(trimmed)) {
            if (!config.audio().spotifyUrlsEnabled()) {
                return Identifier.error(i18n.text("music.spotify_disabled"));
            }
            try {
                return SpotifyUrlResolver.resolveSearchQuery(trimmed, config.audio().spotifyResolveTimeoutSeconds())
                        .map(queryText -> Identifier.ok("ytsearch:" + queryText))
                        .orElseGet(() -> Identifier.error(i18n.text("music.spotify_unreadable")));
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return Identifier.error(i18n.text("music.spotify_interrupted"));
            } catch (Exception ex) {
                log.warn("Spotify URL resolution failed for {}", trimmed, ex);
                return Identifier.error(i18n.text("music.spotify_failed"));
            }
        }
        if (lower.startsWith("http://") || lower.startsWith("https://")
                || lower.startsWith("ytsearch:") || lower.startsWith("scsearch:")) {
            return Identifier.ok(trimmed);
        }
        if (config.audio().localFilesEnabled()) {
            Path path = Path.of(trimmed);
            if (Files.exists(path)) {
                return Identifier.ok(path.toAbsolutePath().toString());
            }
        }
        return Identifier.ok("ytsearch:" + trimmed);
    }

    private void emit(Consumer<LoadReport> callback, LoadReport report) {
        try {
            callback.accept(report);
        } catch (RuntimeException ex) {
            log.warn("Music callback failed", ex);
        }
    }

    private void emitSearch(Consumer<SearchResult> callback, SearchResult result) {
        try {
            callback.accept(result);
        } catch (RuntimeException ex) {
            log.warn("Search callback failed", ex);
        }
    }

    private boolean tooLong(AudioTrack track) {
        long maxSeconds = config.bot().maxTrackSeconds();
        return maxSeconds > 0
                && track.getDuration() != Long.MAX_VALUE
                && Math.round(track.getDuration() / 1000.0) > maxSeconds;
    }

    private List<AudioTrack> selectedOrPlaylistTracks(AudioPlaylist playlist) {
        if (playlist.getSelectedTrack() != null) {
            return List.of(playlist.getSelectedTrack());
        }
        return new ArrayList<>(playlist.getTracks());
    }

    private record Identifier(boolean success, String value, String error) {
        static Identifier ok(String value) {
            return new Identifier(true, value, "");
        }

        static Identifier error(String message) {
            return new Identifier(false, "", message);
        }
    }
}
