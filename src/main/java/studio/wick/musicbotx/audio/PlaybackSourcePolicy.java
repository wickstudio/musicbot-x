package studio.wick.musicbotx.audio;

import java.net.URI;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

public final class PlaybackSourcePolicy {
    private static final Pattern WINDOWS_ABSOLUTE_PATH = Pattern.compile("^[a-zA-Z]:[\\\\/].*");
    private static final boolean WINDOWS_HOST = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    private final Path applicationDirectory;
    private final Path localMediaRoot;

    public PlaybackSourcePolicy(Path configPath) {
        Path absoluteConfig = configPath.toAbsolutePath().normalize();
        Path parent = absoluteConfig.getParent();
        this.applicationDirectory = parent == null ? Path.of(".").toAbsolutePath().normalize() : parent;
        this.localMediaRoot = applicationDirectory.resolve("media").normalize();
    }

    public void requirePublicHttpUrl(String raw) throws RejectedSourceException {
        try {
            URI uri = new URI(raw);
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!("http".equals(scheme) || "https".equals(scheme))
                    || uri.getHost() == null
                    || uri.getHost().isBlank()
                    || uri.getUserInfo() != null) {
                throw new RejectedSourceException("URL must be a public HTTP or HTTPS resource.");
            }
            PublicNetworkPolicy.resolvePublic(uri.getHost());
        } catch (URISyntaxException | IllegalArgumentException | java.net.UnknownHostException ex) {
            throw new RejectedSourceException("URL is unavailable or does not resolve to a public network.", ex);
        }
    }

    public Optional<Path> resolveLocalFile(String raw) throws RejectedSourceException {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        // Path.of follows the host operating system. Reject Windows absolute and UNC forms
        // explicitly so a Linux deployment cannot mistake them for harmless search text.
        if (raw.startsWith("\\\\") || (!WINDOWS_HOST && WINDOWS_ABSOLUTE_PATH.matcher(raw).matches())) {
            throw new RejectedSourceException("Local playback is limited to regular files in the media folder.");
        }

        final Path requested;
        try {
            Path input = Path.of(raw);
            if (input.isAbsolute()) {
                requested = input.normalize();
            } else if (input.getNameCount() > 1 && "media".equalsIgnoreCase(input.getName(0).toString())) {
                requested = applicationDirectory.resolve(input).normalize();
            } else {
                requested = localMediaRoot.resolve(input).normalize();
            }
        } catch (InvalidPathException ex) {
            return Optional.empty();
        }

        if (!requested.startsWith(localMediaRoot)) {
            throw new RejectedSourceException("Local playback is limited to regular files in the media folder.");
        }
        if (!Files.exists(requested)) {
            return Optional.empty();
        }
        if (!Files.isRegularFile(requested)) {
            throw new RejectedSourceException("Local playback is limited to regular files in the media folder.");
        }
        try {
            Path realRoot = localMediaRoot.toRealPath();
            Path realFile = requested.toRealPath();
            if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile)) {
                throw new RejectedSourceException("Local playback is limited to regular files in the media folder.");
            }
            return Optional.of(realFile);
        } catch (java.io.IOException ex) {
            throw new RejectedSourceException("Local media file could not be validated.", ex);
        }
    }

    public Path localMediaRoot() {
        return localMediaRoot;
    }

    public static final class RejectedSourceException extends Exception {
        public RejectedSourceException(String message) {
            super(message);
        }

        public RejectedSourceException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
