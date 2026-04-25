package studio.wick.musicbotx;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.time.Duration;
import java.time.Instant;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.OnlineStatus;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.audio.AudioModuleConfig;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.utils.cache.CacheFlag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.audio.MusicService;
import studio.wick.musicbotx.commands.CommandRegistry;
import studio.wick.musicbotx.config.AppConfig;
import studio.wick.musicbotx.dashboard.DashboardFrame;
import studio.wick.musicbotx.discord.DiscordEventListener;
import studio.wick.musicbotx.discord.SearchSessionStore;
import studio.wick.musicbotx.i18n.I18n;
import studio.wick.musicbotx.settings.SettingsStore;

public final class BotRuntime {
    private static final Logger log = LoggerFactory.getLogger(BotRuntime.class);

    private final AppConfig config;
    private final I18n i18n;
    private final SettingsStore settingsStore;
    private final MusicService musicService;
    private final SearchSessionStore searchSessions = new SearchSessionStore();
    private final CommandRegistry commandRegistry;
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final Instant startedAt = Instant.now();

    private volatile JDA jda;
    private volatile DashboardFrame dashboard;

    public BotRuntime(AppConfig config) {
        this.config = config;
        this.i18n = I18n.load(config.bot().language());
        this.settingsStore = new SettingsStore(config);
        this.musicService = new MusicService(config, settingsStore, i18n);
        this.commandRegistry = new CommandRegistry(this);
    }

    public void start() throws InterruptedException {
        if (config.discord().token().isBlank() || "PUT_YOUR_BOT_TOKEN_HERE".equals(config.discord().token())) {
            throw new IllegalStateException("Bot token is missing. Edit config.txt beside musicbot-x.jar or set MUSICBOTX_TOKEN.");
        }

        logEvent("Starting MusicBot X...");
        logEvent("Loaded config from " + config.configPath() + ".");
        logEvent("Active language: " + i18n.languageCode() + " (" + i18n.language() + ").");
        JDABuilder builder = JDABuilder.createDefault(config.discord().token())
                .enableIntents(GatewayIntent.GUILD_VOICE_STATES)
                .enableCache(CacheFlag.VOICE_STATE)
                .disableCache(CacheFlag.ACTIVITY, CacheFlag.CLIENT_STATUS, CacheFlag.ONLINE_STATUS,
                        CacheFlag.EMOJI, CacheFlag.STICKER, CacheFlag.SCHEDULED_EVENTS)
                .setStatus(parseStatus(config.discord().onlineStatus()))
                .setActivity(parseActivity(config.discord().activity()))
                .addEventListeners(new DiscordEventListener(this))
                .setAudioModuleConfig(new AudioModuleConfig()
                        .withDaveSessionFactory(new moe.kyokobot.libdave.jda.LDJDADaveSessionFactory(
                                new moe.kyokobot.libdave.NativeDaveFactory())));
        if (config.commands().prefixEnabled()) {
            builder.enableIntents(GatewayIntent.GUILD_MESSAGES, GatewayIntent.MESSAGE_CONTENT);
            logEvent("Prefix commands enabled with prefix `" + config.commands().prefix() + "`.");
        }

        jda = builder.build().awaitReady();
        autoJoinConfiguredChannel();
        logEvent("Connected as " + jda.getSelfUser().getName() + " on " + jda.getGuilds().size() + " guild(s).");
    }

    public void shutdown() {
        if (!shuttingDown.compareAndSet(false, true)) {
            return;
        }
        logEvent("Shutting down MusicBot X...");
        if (jda != null) {
            jda.getGuilds().forEach(guild -> guild.getAudioManager().closeAudioConnection());
            jda.shutdown();
        }
        musicService.destroyAll();
        log.info("MusicBot X stopped.");
    }

    public void attachDashboard(DashboardFrame dashboard) {
        this.dashboard = dashboard;
    }

    public AppConfig config() {
        return config;
    }

    public I18n i18n() {
        return i18n;
    }

    public String t(String key, Object... args) {
        return i18n.text(key, args);
    }

    public SettingsStore settingsStore() {
        return settingsStore;
    }

    public MusicService music() {
        return musicService;
    }

    public SearchSessionStore searchSessions() {
        return searchSessions;
    }

    public CommandRegistry commands() {
        return commandRegistry;
    }

    public JDA jda() {
        return jda;
    }

    public void refreshSlashCommands() {
        JDA localJda = jda;
        if (localJda == null) {
            logEvent("Cannot refresh slash commands before JDA is ready.");
            return;
        }
        commandRegistry.upsert(localJda, true);
    }

    public void stopAllPlayback() {
        musicService.stopAll();
        logEvent("Stopped playback on all guilds.");
    }

    public boolean isOwner(long userId) {
        return config.discord().ownerIds().contains(userId);
    }

    public RuntimeStats stats() {
        JDA localJda = jda;
        Duration uptime = Duration.between(startedAt, Instant.now());
        return new RuntimeStats(
                localJda == null ? "Starting" : localJda.getStatus().name(),
                localJda == null ? "Connecting" : localJda.getSelfUser().getAsTag(),
                formatDuration(uptime),
                localJda == null ? 0 : localJda.getGuilds().size(),
                musicService.activePlayers(),
                musicService.queuedTracks(),
                settingsStore.guildCount(),
                config.commands().mode(),
                config.commands().prefix(),
                config.voice().autoJoinEnabled()
                        ? (config.voice().autoJoinChannelId() > 0
                        ? config.voice().autoJoinChannelId() + (config.voice().stayConnected() ? " / stay" : " / join")
                        : "Missing channel")
                        : "Disabled"
        );
    }

    public void logEvent(String message) {
        log.info(message);
        DashboardFrame frame = dashboard;
        if (frame != null) {
            frame.appendLog(message);
        }
    }

    private static OnlineStatus parseStatus(String value) {
        OnlineStatus status = OnlineStatus.fromKey(value == null ? "" : value.toLowerCase(Locale.ROOT));
        if (status != null) {
            return status;
        }
        try {
            return OnlineStatus.valueOf(value == null ? "ONLINE" : value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return OnlineStatus.ONLINE;
        }
    }

    private static Activity parseActivity(AppConfig.Activity configured) {
        if (configured == null || configured.text() == null || configured.text().isBlank()) {
            return null;
        }
        String type = configured.type() == null ? "PLAYING" : configured.type().toUpperCase(Locale.ROOT);
        return switch (type) {
            case "LISTENING" -> Activity.listening(configured.text());
            case "WATCHING" -> Activity.watching(configured.text());
            case "STREAMING" -> Activity.streaming(configured.text(), "https://twitch.tv/wickstudio");
            default -> Activity.playing(configured.text());
        };
    }

    private void autoJoinConfiguredChannel() {
        if (!config.voice().autoJoinEnabled()) {
            return;
        }
        long channelId = config.voice().autoJoinChannelId();
        if (channelId <= 0) {
            logEvent("Voice auto-join is enabled, but voice.auto_join.channel_id is not set.");
            return;
        }
        for (Guild guild : jda.getGuilds()) {
            VoiceChannel channel = guild.getVoiceChannelCache().getElementById(channelId);
            if (channel == null) {
                continue;
            }
            if (!guild.getSelfMember().hasPermission(channel, Permission.VOICE_CONNECT, Permission.VOICE_SPEAK)) {
                logEvent("Cannot auto-join " + channel.getName() + ": missing Connect or Speak permission.");
                return;
            }
            guild.getAudioManager().openAudioConnection(channel);
            musicService.get(guild);
            logEvent("Auto-joined voice channel " + channel.getName() + " in " + guild.getName() + ".");
            return;
        }
        logEvent("Voice auto-join channel " + channelId + " was not found in any connected guild.");
    }

    private static String formatDuration(Duration duration) {
        long seconds = Math.max(0, duration.toSeconds());
        long hours = seconds / 3600;
        long minutes = (seconds % 3600) / 60;
        long remainingSeconds = seconds % 60;
        if (hours > 0) {
            return "%dh %02dm %02ds".formatted(hours, minutes, remainingSeconds);
        }
        return "%dm %02ds".formatted(minutes, remainingSeconds);
    }
}
