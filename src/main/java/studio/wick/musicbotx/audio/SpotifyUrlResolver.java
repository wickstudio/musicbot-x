package studio.wick.musicbotx.audio;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyUrlResolver {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Pattern EMBED_SOURCE = Pattern.compile("src=\\\"([^\\\"]+)\\\"");
    private static final String NEXT_DATA_MARKER = "<script id=\"__NEXT_DATA__\" type=\"application/json\">";

    private SpotifyUrlResolver() {
    }

    public static boolean isSpotifyUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return false;
        }
        String lower = raw.toLowerCase(Locale.ROOT);
        return lower.startsWith("https://open.spotify.com/")
                || lower.startsWith("http://open.spotify.com/")
                || lower.startsWith("https://spotify.link/")
                || lower.startsWith("http://spotify.link/");
    }

    public static Optional<ResolvedItem> resolve(String spotifyUrl, int timeoutSeconds, int maxPlaylistTracks)
            throws IOException, InterruptedException {
        int timeout = Math.max(1, timeoutSeconds);
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeout))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        JsonNode metadata = readJson(client, URI.create("https://open.spotify.com/oembed?url="
                + URLEncoder.encode(spotifyUrl, StandardCharsets.UTF_8)), timeout);
        String title = text(metadata, "title");
        String author = text(metadata, "author_name");
        URI embedUri = extractEmbedUri(text(metadata, "html")).orElse(null);

        if (isPlaylistEmbed(embedUri)) {
            List<String> tracks = readPlaylistTracks(client, embedUri, timeout, maxPlaylistTracks);
            if (!tracks.isEmpty()) {
                return Optional.of(new ResolvedItem(title, spotifyUrl, true, tracks));
            }
            return Optional.empty();
        }

        String query = searchQuery(title, author);
        if (query.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new ResolvedItem(title, spotifyUrl, false, List.of(query)));
    }

    private static JsonNode readJson(HttpClient client, URI uri, int timeoutSeconds)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Accept", "application/json")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Spotify returned HTTP " + response.statusCode());
        }
        return MAPPER.readTree(response.body());
    }

    private static List<String> readPlaylistTracks(HttpClient client, URI embedUri, int timeoutSeconds, int maxTracks)
            throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(embedUri)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .header("Accept", "text/html")
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Spotify embed returned HTTP " + response.statusCode());
        }

        String html = response.body();
        int jsonStart = html.indexOf(NEXT_DATA_MARKER);
        if (jsonStart < 0) {
            return List.of();
        }
        jsonStart += NEXT_DATA_MARKER.length();
        int jsonEnd = html.indexOf("</script>", jsonStart);
        if (jsonEnd < 0) {
            return List.of();
        }

        JsonNode entity = MAPPER.readTree(html.substring(jsonStart, jsonEnd))
                .path("props")
                .path("pageProps")
                .path("state")
                .path("data")
                .path("entity");
        JsonNode trackList = entity.path("trackList");
        if (!trackList.isArray()) {
            return List.of();
        }

        int limit = Math.max(1, maxTracks);
        List<String> tracks = new ArrayList<>(Math.min(limit, trackList.size()));
        for (JsonNode track : trackList) {
            if (tracks.size() >= limit) {
                break;
            }
            String query = searchQuery(text(track, "title"), text(track, "subtitle"));
            if (!query.isBlank()) {
                tracks.add(query);
            }
        }
        return List.copyOf(tracks);
    }

    private static Optional<URI> extractEmbedUri(String html) {
        Matcher matcher = EMBED_SOURCE.matcher(html == null ? "" : html);
        if (!matcher.find()) {
            return Optional.empty();
        }
        try {
            URI uri = URI.create(matcher.group(1).replace("&amp;", "&"));
            if (!"https".equalsIgnoreCase(uri.getScheme()) || !"open.spotify.com".equalsIgnoreCase(uri.getHost())) {
                return Optional.empty();
            }
            return Optional.of(uri);
        } catch (IllegalArgumentException ignored) {
            return Optional.empty();
        }
    }

    private static boolean isPlaylistEmbed(URI uri) {
        return uri != null && uri.getPath() != null && uri.getPath().startsWith("/embed/playlist/");
    }

    private static String searchQuery(String title, String author) {
        return ((title == null ? "" : title) + " " + (author == null ? "" : author))
                .trim()
                .replaceAll("\\s+", " ");
    }

    private static String text(JsonNode root, String field) {
        JsonNode node = root == null ? null : root.get(field);
        return node == null || node.isNull() ? "" : node.asText("").trim();
    }

    public record ResolvedItem(String title, String sourceUrl, boolean playlist, List<String> searchQueries) {
        public ResolvedItem {
            title = title == null || title.isBlank() ? "Spotify playlist" : title;
            sourceUrl = sourceUrl == null ? "" : sourceUrl;
            searchQueries = searchQueries == null ? List.of() : List.copyOf(searchQueries);
        }
    }
}
