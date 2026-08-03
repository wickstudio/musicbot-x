package studio.wick.musicbotx.discord;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import java.time.Instant;
import java.util.List;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.MessageEmbed;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.audio.LoadReport;
import studio.wick.musicbotx.audio.QueuedTrack;
import studio.wick.musicbotx.audio.QueueSnapshot;
import studio.wick.musicbotx.audio.TrackRequest;
import studio.wick.musicbotx.util.TextSanitizer;
import studio.wick.musicbotx.util.TimeUtil;

public final class MessageFactory {
    private MessageFactory() {
    }

    public static MessageEmbed simple(BotRuntime runtime, String title, String description) {
        return base(runtime, title)
                .setDescription(TextSanitizer.safe(description))
                .build();
    }

    public static MessageEmbed error(BotRuntime runtime, String message) {
        return base(runtime, "MusicBot X")
                .setColor(0xEF4444)
                .setDescription("**" + runtime.t("error.heading") + "**\n" + TextSanitizer.safe(message))
                .addField(runtime.t("error.try_again_title"), runtime.t("error.try_again_body"), false)
                .build();
    }

    public static MessageEmbed loadResult(BotRuntime runtime, LoadReport report) {
        EmbedBuilder embed = base(runtime, report.startedPlayback()
                ? runtime.t("embed.now_playing")
                : runtime.t("embed.added_to_queue"));
        if (isWebUri(report.uri())) {
            embed.setTitle(TextSanitizer.clamp(report.title(), 256), report.uri());
        } else {
            embed.setTitle(TextSanitizer.clamp(report.title(), 256));
        }
        embed.setDescription(TextSanitizer.safe(report.details()))
                .addField(runtime.t("embed.loaded"), runtime.t("embed.track_count", report.loadedTracks()), true)
                .addField(runtime.t("embed.skipped"), runtime.t("embed.track_count", report.skippedTracks()), true)
                .addField(runtime.t("embed.controls"), runtime.t("embed.controls_hint"), false);
        return embed.build();
    }

    public static MessageEmbed nowPlaying(BotRuntime runtime, Guild guild) {
        QueueSnapshot snapshot = runtime.music().snapshot(guild);
        EmbedBuilder embed = base(runtime, runtime.t("embed.now_playing"));
        if (snapshot.nowPlaying() == null) {
            embed.setDescription(runtime.t("embed.no_active_track", runtime.config().commands().prefix()));
            return embed.build();
        }
        QueuedTrack current = snapshot.nowPlaying();
        AudioTrack track = current.track();
        TrackRequest request = current.request();
        if (isWebUri(track.getInfo().uri)) {
            embed.setTitle(TextSanitizer.clamp(track.getInfo().title, 256), track.getInfo().uri);
        } else {
            embed.setTitle(TextSanitizer.clamp(track.getInfo().title, 256));
        }
        embed.setDescription(runtime.t("embed.now_playing_status",
                        snapshot.paused() ? runtime.t("player.paused") : runtime.t("player.playing"),
                        TimeUtil.formatDuration(track.getPosition(), runtime.t("time.live")),
                        TimeUtil.formatDuration(track.getDuration(), runtime.t("time.live")),
                        snapshot.volume(),
                        runtime.i18n().loopModeLabel(snapshot.loopMode()),
                        snapshot.upcoming().size()))
                .addField(runtime.t("embed.requested_by"), request == null ? runtime.t("generic.unknown") : TextSanitizer.safe(request.username()), true)
                .addField(runtime.t("embed.source"), sourceLabel(runtime, track.getInfo().uri), true);
        if (!snapshot.upcoming().isEmpty()) {
            embed.addField(runtime.t("embed.up_next"), trackLink(snapshot.upcoming().get(0), 80), false);
        }
        return embed.build();
    }

    public static MessageEmbed queue(BotRuntime runtime, Guild guild) {
        QueueSnapshot snapshot = runtime.music().snapshot(guild);
        EmbedBuilder embed = base(runtime, runtime.t("embed.queue"));
        if (snapshot.nowPlaying() != null) {
            embed.addField(runtime.t("embed.now"), trackLink(snapshot.nowPlaying(), 180), false);
        }
        if (snapshot.upcoming().isEmpty()) {
            embed.setDescription(runtime.t("embed.queue_empty", runtime.config().commands().prefix()));
            return embed.build();
        }
        StringBuilder body = new StringBuilder();
        List<QueuedTrack> tracks = snapshot.upcoming();
        for (int i = 0; i < tracks.size() && i < 10; i++) {
            QueuedTrack queued = tracks.get(i);
            body.append('`').append(i + 1).append(".` ")
                    .append(trackLink(queued, 72))
                    .append(" `").append(TimeUtil.formatDuration(queued.track().getDuration(), runtime.t("time.live"))).append("`")
                    .append('\n');
        }
        if (tracks.size() > 10) {
            body.append("\n").append(runtime.t("embed.queue_more", tracks.size() - 10));
        }
        embed.setDescription(body.toString())
                .addField(runtime.t("embed.loop"), runtime.i18n().loopModeLabel(snapshot.loopMode()), true)
                .addField(runtime.t("embed.volume"), snapshot.volume() + "%", true);
        return embed.build();
    }

    public static ActionRow playerControls(BotRuntime runtime, boolean paused) {
        return ActionRow.of(
                paused ? Button.success(CustomIds.RESUME, runtime.t("button.resume")) : Button.secondary(CustomIds.PAUSE, runtime.t("button.pause")),
                Button.primary(CustomIds.SKIP, runtime.t("button.skip")),
                Button.secondary(CustomIds.QUEUE, runtime.t("button.queue")),
                Button.danger(CustomIds.STOP, runtime.t("button.stop"))
        );
    }

    public static ActionRow volumeControls(BotRuntime runtime) {
        return ActionRow.of(
                Button.secondary(CustomIds.VOLUME_DOWN, "Vol -"),
                Button.secondary(CustomIds.VOLUME_UP, "Vol +")
        );
    }

    public static ActionRow searchMenu(BotRuntime runtime, String sessionId, List<AudioTrack> tracks) {
        StringSelectMenu.Builder menu = StringSelectMenu.create(CustomIds.SEARCH + sessionId)
                .setPlaceholder(runtime.t("search.menu_placeholder"))
                .setRequiredRange(1, 1);
        for (int i = 0; i < tracks.size(); i++) {
            AudioTrack track = tracks.get(i);
            menu.addOption(
                    TextSanitizer.clamp(track.getInfo().title, 90),
                    String.valueOf(i),
                    TextSanitizer.clamp(TimeUtil.formatDuration(track.getDuration(), runtime.t("time.live")) + " - " + track.getInfo().author, 90)
            );
        }
        return ActionRow.of(menu.build());
    }

    private static EmbedBuilder base(BotRuntime runtime, String title) {
        return new EmbedBuilder()
                .setColor(runtime.config().bot().embedColor())
                .setAuthor(runtime.config().bot().brandName(), runtime.config().bot().github(), null)
                .setTitle(title)
                .setTimestamp(Instant.now())
                .setFooter("MusicBot X", null);
    }

    public static String trackLink(QueuedTrack queued, int maxTitleLength) {
        return markdownLink(queued.title(), queued.uri(), maxTitleLength);
    }

    public static String markdownLink(String title, String uri, int maxTitleLength) {
        String safeTitle = TextSanitizer.clamp(title, maxTitleLength)
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("(", "\\(")
                .replace(")", "\\)");
        if (!isWebUri(uri)) {
            return safeTitle;
        }
        String safeUri = uri.replace(")", "%29").replace(" ", "%20");
        return "[" + safeTitle + "](" + safeUri + ")";
    }

    private static String sourceLabel(BotRuntime runtime, String uri) {
        if (uri == null || uri.isBlank()) {
            return runtime.t("generic.unknown");
        }
        String lower = uri.toLowerCase();
        if (lower.contains("youtube.com") || lower.contains("youtu.be")) {
            return "YouTube";
        }
        if (lower.contains("soundcloud.com")) {
            return "SoundCloud";
        }
        if (lower.contains("bandcamp.com")) {
            return "Bandcamp";
        }
        if (lower.contains("vimeo.com")) {
            return "Vimeo";
        }
        if (lower.contains("twitch.tv")) {
            return "Twitch";
        }
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return runtime.t("source.http_stream");
        }
        return runtime.t("source.local_file");
    }

    private static boolean isWebUri(String uri) {
        return uri != null && (uri.startsWith("http://") || uri.startsWith("https://"));
    }
}
