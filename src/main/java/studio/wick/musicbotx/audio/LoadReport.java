package studio.wick.musicbotx.audio;

public record LoadReport(
        boolean success,
        String title,
        String uri,
        String details,
        int loadedTracks,
        int skippedTracks,
        boolean startedPlayback
) {
    public static LoadReport error(String details) {
        return new LoadReport(false, "Load failed", null, details, 0, 0, false);
    }
}
