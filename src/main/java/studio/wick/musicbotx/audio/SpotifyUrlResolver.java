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
import java.util.Locale;
import java.util.Optional;

public final class SpotifyUrlResolver {
    private static final ObjectMapper MAPPER = new ObjectMapper();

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

    public static Optional<String> resolveSearchQuery(String spotifyUrl, int timeoutSeconds) throws IOException, InterruptedException {
        int timeout = Math.max(1, timeoutSeconds);
        String encoded = URLEncoder.encode(spotifyUrl, StandardCharsets.UTF_8);
        URI uri = URI.create("https://open.spotify.com/oembed?url=" + encoded);
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(timeout))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(timeout))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            return Optional.empty();
        }

        JsonNode root = MAPPER.readTree(response.body());
        String title = text(root, "title");
        String author = text(root, "author_name");
        if (title.isBlank() && author.isBlank()) {
            return Optional.empty();
        }
        String query = (title + " " + author).trim().replaceAll("\\s+", " ");
        return query.isBlank() ? Optional.empty() : Optional.of(query);
    }

    private static String text(JsonNode root, String field) {
        JsonNode node = root == null ? null : root.get(field);
        return node == null || node.isNull() ? "" : node.asText("").trim();
    }
}
