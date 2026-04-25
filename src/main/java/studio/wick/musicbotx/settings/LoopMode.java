package studio.wick.musicbotx.settings;

public enum LoopMode {
    OFF("Off"),
    TRACK("Track"),
    QUEUE("Queue");

    private final String label;

    LoopMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static LoopMode parse(String value) {
        if (value == null || value.isBlank()) {
            return OFF;
        }
        try {
            return LoopMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException ignored) {
            return OFF;
        }
    }
}
