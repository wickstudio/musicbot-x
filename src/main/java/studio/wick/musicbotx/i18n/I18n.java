package studio.wick.musicbotx.i18n;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.settings.LoopMode;

public final class I18n {
    private static final Logger log = LoggerFactory.getLogger(I18n.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String FALLBACK_LANGUAGE = "english";
    private static final Set<String> SUPPORTED_LANGUAGES = Set.of(
            "arabic", "english", "turkish", "spanish", "russian", "french", "germany");

    private final String language;
    private final Map<String, String> messages;

    private I18n(String language, Map<String, String> messages) {
        this.language = language;
        this.messages = Map.copyOf(messages);
    }

    public static I18n load(String configuredLanguage) {
        String normalized = normalize(configuredLanguage);
        Map<String, String> messages = new LinkedHashMap<>(readLanguage(FALLBACK_LANGUAGE));
        if (!FALLBACK_LANGUAGE.equals(normalized)) {
            messages.putAll(readLanguage(normalized));
        }
        return new I18n(normalized, messages);
    }

    public String language() {
        return language;
    }

    public String languageCode() {
        return switch (language) {
            case "arabic" -> "ar";
            case "turkish" -> "tr";
            case "spanish" -> "es";
            case "russian" -> "ru";
            case "french" -> "fr";
            case "germany" -> "de";
            default -> "en";
        };
    }

    public String text(String key, Object... args) {
        String template = messages.getOrDefault(key, key);
        for (int i = 0; i < args.length; i++) {
            template = template.replace("{" + i + "}", String.valueOf(args[i]));
        }
        return template;
    }

    public String loopModeLabel(LoopMode mode) {
        LoopMode safeMode = mode == null ? LoopMode.OFF : mode;
        return text("loop." + safeMode.name().toLowerCase(Locale.ROOT));
    }

    public static String normalize(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_');
        return switch (value) {
            case "ar", "arabic" -> "arabic";
            case "en", "eng", "english" -> "english";
            case "tr", "turkish" -> "turkish";
            case "es", "spanish" -> "spanish";
            case "ru", "russian" -> "russian";
            case "fr", "french" -> "french";
            case "de", "deutsch", "german", "germany" -> "germany";
            default -> {
                if (!value.isBlank()) {
                    log.warn("Unsupported language '{}'. Falling back to English.", raw);
                }
                yield FALLBACK_LANGUAGE;
            }
        };
    }

    public static boolean isSupported(String language) {
        return SUPPORTED_LANGUAGES.contains(normalize(language));
    }

    private static Map<String, String> readLanguage(String language) {
        String resource = "/languages/" + language + ".json";
        try (InputStream input = I18n.class.getResourceAsStream(resource)) {
            if (input == null) {
                log.warn("Missing language resource {}.", resource);
                return Map.of();
            }
            JsonNode root = MAPPER.readTree(input);
            Map<String, String> values = new LinkedHashMap<>();
            flatten("", root, values);
            return values;
        } catch (IOException ex) {
            log.warn("Could not load language resource {}.", resource, ex);
            return Map.of();
        }
    }

    private static void flatten(String prefix, JsonNode node, Map<String, String> output) {
        if (node == null || node.isNull()) {
            return;
        }
        if (node.isObject()) {
            node.fields().forEachRemaining(entry -> {
                String key = prefix.isBlank() ? entry.getKey() : prefix + "." + entry.getKey();
                flatten(key, entry.getValue(), output);
            });
            return;
        }
        if (node.isValueNode()) {
            output.put(prefix, node.asText(""));
        }
    }
}
