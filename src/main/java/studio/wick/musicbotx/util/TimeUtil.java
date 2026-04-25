package studio.wick.musicbotx.util;

public final class TimeUtil {
    private TimeUtil() {
    }

    public static String formatDuration(long duration) {
        return formatDuration(duration, "LIVE");
    }

    public static String formatDuration(long duration, String liveLabel) {
        if (duration == Long.MAX_VALUE || duration < 0) {
            return liveLabel == null || liveLabel.isBlank() ? "LIVE" : liveLabel;
        }
        long totalSeconds = Math.round(duration / 1000.0);
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return "%d:%02d:%02d".formatted(hours, minutes, seconds);
        }
        return "%02d:%02d".formatted(minutes, seconds);
    }
}
