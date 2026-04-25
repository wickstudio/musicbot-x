package studio.wick.musicbotx.util;

public final class TextSanitizer {
    private TextSanitizer() {
    }

    public static String safe(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("\u202E", "")
                .replace("@everyone", "@\u0435veryone")
                .replace("@here", "@h\u0435re")
                .trim();
    }

    public static String clamp(String input, int max) {
        String safe = safe(input);
        if (safe.length() <= max) {
            return safe;
        }
        return safe.substring(0, Math.max(0, max - 3)).trim() + "...";
    }
}
