package studio.wick.musicbotx.config;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

public final class ConfigManager {
    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final String DEFAULT_RESOURCE = "/config.example.txt";
    private static final String DEFAULT_CONFIG_FILE = "config.txt";

    private ConfigManager() {
    }

    public static AppConfig load() throws IOException {
        Path configPath = resolveConfigPath();
        if (Files.notExists(configPath)) {
            writeDefaultConfig(configPath);
        }

        Map<String, Object> root;
        try (InputStream input = Files.newInputStream(configPath)) {
            Object loaded = new Yaml().load(input);
            root = loaded instanceof Map<?, ?> map ? castMap(map) : Collections.emptyMap();
        }

        Map<String, Object> discord = section(root, "discord");
        Map<String, Object> activity = section(discord, "activity");
        Map<String, Object> bot = section(root, "bot");
        Map<String, Object> commands = section(root, "commands");
        Map<String, Object> voice = section(root, "voice");
        Map<String, Object> autoJoin = section(voice, "auto_join");
        Map<String, Object> dashboard = section(root, "dashboard");
        Map<String, Object> storage = section(root, "storage");
        Map<String, Object> audio = section(root, "audio");
        Map<String, Object> spotify = section(audio, "spotify");
        Map<String, Object> sources = section(audio, "sources");

        String token = envOrValue("MUSICBOTX_TOKEN", string(discord, "token", ""));
        List<Long> ownerIds = longList(discord, "owner_ids");
        String envOwner = System.getenv("MUSICBOTX_OWNER_ID");
        if (envOwner != null && !envOwner.isBlank()) {
            ownerIds = new ArrayList<>(ownerIds);
            ownerIds.add(parseLong(envOwner, 0));
        }
        ownerIds = ownerIds.stream().filter(id -> id > 0).distinct().toList();

        AppConfig config = new AppConfig(
                new AppConfig.Discord(
                        token,
                        ownerIds,
                        longList(discord, "command_guild_ids"),
                        string(discord, "online_status", "ONLINE"),
                        new AppConfig.Activity(
                                string(activity, "type", "LISTENING"),
                                string(activity, "text", "MusicBot X")
                        )
                ),
                new AppConfig.Bot(
                        string(bot, "brand_name", "MusicBot X"),
                        string(bot, "version", "v1"),
                        envOrValue("MUSICBOTX_LANGUAGE", string(bot, "language", "en")),
                        color(string(bot, "embed_color", "#14B8A6")),
                        string(bot, "support_server", "https://discord.gg/wicks"),
                        string(bot, "github", "https://github.com/wickstudio/musicbot-x"),
                        integer(bot, "default_volume", 80, 0, 150),
                        number(bot, "max_track_seconds", 0),
                        integer(bot, "max_playlist_tracks", 500, 1, 10_000),
                        bool(bot, "stay_in_channel", false)
                ),
                new AppConfig.Commands(
                        commandMode(string(commands, "mode", "BOTH")),
                        commandPrefix(string(commands, "prefix", "!")),
                        bool(commands, "mention_prefix", true),
                        bool(commands, "auto_register_slash_commands", true),
                        integer(commands, "component_timeout_seconds", 300, 0, 86_400),
                        aliases(section(commands, "aliases"))
                ),
                new AppConfig.Voice(
                        bool(autoJoin, "enabled", false),
                        number(autoJoin, "channel_id", 0),
                        bool(autoJoin, "stay_connected", true)
                ),
                new AppConfig.Dashboard(
                        bool(dashboard, "enabled", true),
                        string(dashboard, "title", "MusicBot X Dashboard"),
                        integer(dashboard, "refresh_seconds", 2, 1, 60)
                ),
                new AppConfig.Storage(
                        Paths.get(string(storage, "guild_settings", "data/guild-settings.yml")).toAbsolutePath().normalize()
                ),
                new AppConfig.Audio(
                        integer(audio, "youtube_playlist_pages", 10, 1, 100),
                        integer(audio, "search_results", 10, 1, 25),
                        bool(audio, "local_files_enabled", true),
                        bool(spotify, "enabled", true),
                        integer(spotify, "resolve_timeout_seconds", 5, 1, 30),
                        new AppConfig.Sources(
                                bool(sources, "youtube", true),
                                bool(sources, "soundcloud", true),
                                bool(sources, "bandcamp", true),
                                bool(sources, "vimeo", true),
                                bool(sources, "twitch", true),
                                bool(sources, "http", true)
                        )
                ),
                configPath
        );

        if (config.discord().token().isBlank() || "PUT_YOUR_BOT_TOKEN_HERE".equals(config.discord().token())) {
            log.warn("Bot token is not configured yet. Edit {} or set MUSICBOTX_TOKEN.", config.configPath());
        }
        if (config.discord().ownerIds().isEmpty()) {
            log.warn("No owner IDs are configured. Owner-only safety checks will only allow Discord administrators.");
        }
        return config;
    }

    private static Path resolveConfigPath() {
        String override = System.getProperty("musicbotx.config");
        if (override != null && !override.isBlank()) {
            return Paths.get(override).toAbsolutePath().normalize();
        }
        return applicationDirectory().resolve(DEFAULT_CONFIG_FILE).toAbsolutePath().normalize();
    }

    private static Path applicationDirectory() {
        try {
            Path location = Paths.get(ConfigManager.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            if (Files.isRegularFile(location)) {
                return location.getParent();
            }
            Path workingDirectory = Paths.get("").toAbsolutePath().normalize();
            if (Files.exists(workingDirectory.resolve("pom.xml"))
                    || Files.exists(workingDirectory.resolve(DEFAULT_CONFIG_FILE))) {
                return workingDirectory;
            }
            return location;
        } catch (URISyntaxException | RuntimeException ex) {
            return Paths.get(".").toAbsolutePath().normalize();
        }
    }

    private static void writeDefaultConfig(Path configPath) throws IOException {
        if (configPath.getParent() != null) {
            Files.createDirectories(configPath.getParent());
        }
        Path localTemplate = configPath.getParent() == null
                ? null
                : configPath.getParent().resolve("src/main/resources/config.example.txt").normalize();
        if (localTemplate != null && Files.isRegularFile(localTemplate)) {
            Files.copy(localTemplate, configPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Created default config at {} from {}", configPath, localTemplate);
            return;
        }
        try (InputStream input = ConfigManager.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (input == null) {
                throw new IOException("Missing bundled default config " + DEFAULT_RESOURCE);
            }
            Files.copy(input, configPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Created default config at {}", configPath);
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> map) {
        return (Map<String, Object>) map;
    }

    private static Map<String, Object> section(Map<String, Object> root, String key) {
        Object value = root.get(key);
        return value instanceof Map<?, ?> map ? castMap(map) : Collections.emptyMap();
    }

    private static String envOrValue(String env, String fallback) {
        String value = System.getenv(env);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String string(Map<String, Object> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value);
    }

    private static boolean bool(Map<String, Object> map, String key, boolean fallback) {
        Object value = map.get(key);
        if (value instanceof Boolean b) {
            return b;
        }
        return value == null ? fallback : Boolean.parseBoolean(String.valueOf(value));
    }

    private static long number(Map<String, Object> map, String key, long fallback) {
        Object value = map.get(key);
        if (value instanceof Number n) {
            return n.longValue();
        }
        return value == null ? fallback : parseLong(String.valueOf(value), fallback);
    }

    private static int integer(Map<String, Object> map, String key, int fallback, int min, int max) {
        long value = number(map, key, fallback);
        return (int) Math.max(min, Math.min(max, value));
    }

    private static List<Long> longList(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        List<Long> ids = new ArrayList<>();
        for (Object item : list) {
            long id = item instanceof Number n ? n.longValue() : parseLong(String.valueOf(item), 0);
            if (id > 0) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static Map<String, List<String>> aliases(Map<String, Object> map) {
        Map<String, List<String>> aliases = new LinkedHashMap<>();
        map.forEach((command, raw) -> {
            List<String> values = new ArrayList<>();
            if (raw instanceof List<?> list) {
                for (Object item : list) {
                    if (item != null && !String.valueOf(item).isBlank()) {
                        values.add(String.valueOf(item).trim().toLowerCase(Locale.ROOT));
                    }
                }
            } else if (raw != null && !String.valueOf(raw).isBlank()) {
                values.add(String.valueOf(raw).trim().toLowerCase(Locale.ROOT));
            }
            aliases.put(command.toLowerCase(Locale.ROOT), List.copyOf(values));
        });
        return Collections.unmodifiableMap(aliases);
    }

    private static String commandMode(String raw) {
        String value = raw == null ? "BOTH" : raw.trim().toUpperCase();
        return switch (value) {
            case "SLASH", "PREFIX", "BOTH" -> value;
            default -> "BOTH";
        };
    }

    private static String commandPrefix(String raw) {
        String value = raw == null ? "!" : raw.trim();
        return value.isBlank() ? "!" : value;
    }

    private static long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static Color color(String value) {
        try {
            return Color.decode(value);
        } catch (NumberFormatException ignored) {
            return Color.decode("#14B8A6");
        }
    }
}
