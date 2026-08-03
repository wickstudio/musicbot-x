package studio.wick.musicbotx.settings;

import java.util.Locale;

public enum FilterPreset {
    OFF("Off"),
    BASS_BOOST("Bass Boost"),
    EQUALIZER("Equalizer"),
    KARAOKE("Karaoke"),
    NIGHTCORE("Nightcore");

    private final String label;

    FilterPreset(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static FilterPreset parse(String value) {
        if (value == null || value.isBlank()) {
            return OFF;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if ("BASSBOOST".equals(normalized)) {
            normalized = "BASS_BOOST";
        }
        try {
            return FilterPreset.valueOf(normalized);
        } catch (IllegalArgumentException ignored) {
            return OFF;
        }
    }

    public static boolean isSupported(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return "BASSBOOST".equals(normalized) || java.util.Arrays.stream(values())
                .anyMatch(preset -> preset.name().equals(normalized));
    }
}
