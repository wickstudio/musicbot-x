package studio.wick.musicbotx.settings;

import java.io.IOException;
import java.io.InputStream;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import studio.wick.musicbotx.config.AppConfig;

public final class SettingsStore {
    private static final Logger log = LoggerFactory.getLogger(SettingsStore.class);

    private final Path path;
    private final int defaultVolume;
    private final ConcurrentHashMap<Long, GuildSettings> settings = new ConcurrentHashMap<>();

    public SettingsStore(AppConfig config) {
        this.path = config.storage().guildSettings();
        this.defaultVolume = config.bot().defaultVolume();
        load();
    }

    public GuildSettings get(long guildId) {
        return settings.computeIfAbsent(guildId, ignored -> new GuildSettings(defaultVolume));
    }

    public void save() {
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }

            Map<String, Object> root = new LinkedHashMap<>();
            Map<String, Object> guilds = new LinkedHashMap<>();
            settings.forEach((guildId, guildSettings) -> guilds.put(String.valueOf(guildId), toMap(guildSettings)));
            root.put("guilds", guilds);

            DumperOptions options = new DumperOptions();
            options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
            options.setPrettyFlow(true);
            Yaml yaml = new Yaml(options);

            Path temp = path.resolveSibling(path.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp)) {
                yaml.dump(root, writer);
            }
            Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException ex) {
            log.warn("Failed to save guild settings to {}", path, ex);
        }
    }

    public int guildCount() {
        return settings.size();
    }

    private void load() {
        if (Files.notExists(path)) {
            return;
        }
        try (InputStream input = Files.newInputStream(path)) {
            Object loaded = new Yaml().load(input);
            if (!(loaded instanceof Map<?, ?> root)) {
                return;
            }
            Object guildsRaw = root.get("guilds");
            if (!(guildsRaw instanceof Map<?, ?> guilds)) {
                return;
            }
            guilds.forEach((idRaw, valueRaw) -> {
                long guildId = parseLong(String.valueOf(idRaw), 0);
                if (guildId <= 0 || !(valueRaw instanceof Map<?, ?> map)) {
                    return;
                }
                settings.put(guildId, fromMap(map));
            });
            log.info("Loaded {} guild setting entries from {}", settings.size(), path);
        } catch (IOException ex) {
            log.warn("Failed to load guild settings from {}", path, ex);
        }
    }

    private GuildSettings fromMap(Map<?, ?> map) {
        Object loopMode = map.get("loop_mode");
        Object filterPreset = map.get("filter_preset");
        return new GuildSettings(
                longValue(map, "text_channel_id", 0),
                longValue(map, "voice_channel_id", 0),
                longValue(map, "dj_role_id", 0),
                (int) longValue(map, "volume", defaultVolume),
                LoopMode.parse(String.valueOf(loopMode == null ? "OFF" : loopMode)),
                FilterPreset.parse(String.valueOf(filterPreset == null ? "OFF" : filterPreset))
        );
    }

    private Map<String, Object> toMap(GuildSettings settings) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (settings.textChannelId() > 0) {
            map.put("text_channel_id", settings.textChannelId());
        }
        if (settings.voiceChannelId() > 0) {
            map.put("voice_channel_id", settings.voiceChannelId());
        }
        if (settings.djRoleId() > 0) {
            map.put("dj_role_id", settings.djRoleId());
        }
        if (settings.volume() != defaultVolume) {
            map.put("volume", settings.volume());
        }
        if (settings.loopMode() != LoopMode.OFF) {
            map.put("loop_mode", settings.loopMode().name());
        }
        if (settings.filterPreset() != FilterPreset.OFF) {
            map.put("filter_preset", settings.filterPreset().name());
        }
        return map;
    }

    private static long longValue(Map<?, ?> map, String key, long fallback) {
        Object value = map.get(key);
        if (value instanceof Number n) {
            return n.longValue();
        }
        return value == null ? fallback : parseLong(String.valueOf(value), fallback);
    }

    private static long parseLong(String value, long fallback) {
        try {
            return Long.parseLong(value.trim());
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
