package studio.wick.musicbotx.discord;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.entities.channel.middleman.GuildChannel;
import net.dv8tion.jda.api.entities.channel.concrete.VoiceChannel;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.audio.LoadReport;
import studio.wick.musicbotx.settings.FilterPreset;
import studio.wick.musicbotx.settings.GuildSettings;
import studio.wick.musicbotx.settings.LoopMode;

public final class PrefixCommandDispatcher {
    private final BotRuntime runtime;
    private final Map<String, String> aliases = new HashMap<>();

    public PrefixCommandDispatcher(BotRuntime runtime) {
        this.runtime = runtime;
        List.of("play", "search", "nowplaying", "queue", "skip", "pause", "resume", "stop",
                "volume", "filter", "loop", "shuffle", "remove", "settings", "help")
                .forEach(name -> aliases.put(name, name));
        runtime.config().commands().aliases().forEach((command, values) ->
                values.forEach(alias -> aliases.put(alias.toLowerCase(Locale.ROOT), command.toLowerCase(Locale.ROOT))));
    }

    public void handle(MessageReceivedEvent event) {
        if (!runtime.config().commands().prefixEnabled()
                || event.isWebhookMessage()
                || event.getAuthor().isBot()
                || !event.isFromGuild()) {
            return;
        }

        String content = event.getMessage().getContentRaw();
        String prefix = resolvePrefix(content, event);
        if (prefix == null) {
            return;
        }

        String payload = content.substring(prefix.length()).trim();
        if (payload.isBlank()) {
            return;
        }

        String[] split = payload.split("\\s+", 2);
        String command = aliases.get(split[0].toLowerCase(Locale.ROOT));
        String args = split.length > 1 ? split[1].trim() : "";
        if (command == null) {
            return;
        }

        switch (command) {
            case "play" -> play(event, args);
            case "search" -> search(event, args);
            case "nowplaying" -> nowPlaying(event);
            case "queue" -> queue(event);
            case "skip" -> skip(event);
            case "pause" -> pause(event);
            case "resume" -> resume(event);
            case "stop" -> stop(event);
            case "volume" -> volume(event, args);
            case "filter" -> filter(event, args);
            case "loop" -> loop(event, args);
            case "shuffle" -> shuffle(event);
            case "remove" -> remove(event, args);
            case "settings" -> settings(event, args);
            case "help" -> help(event);
            default -> { }
        }
    }

    private void play(MessageReceivedEvent event, String args) {
        if (args.isBlank()) {
            reply(event, MessageFactory.error(runtime, runtime.t("usage.play", runtime.config().commands().prefix())));
            return;
        }
        if (!joinVoiceIfNeeded(event)) {
            return;
        }
        runtime.music().loadAndQueue(event.getGuild(), event.getMember(), args, false, report -> {
            if (!report.success()) {
                reply(event, MessageFactory.error(runtime, report.details()));
                return;
            }
            event.getChannel().sendMessageEmbeds(MessageFactory.loadResult(runtime, report))
                    .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                            MessageFactory.volumeControls(runtime))
                    .queue(message -> ComponentTimeouts.schedule(runtime, message),
                            error -> runtime.logEvent("Could not send prefix play response: " + error.getMessage()));
        });
    }

    private void search(MessageReceivedEvent event, String args) {
        if (args.isBlank()) {
            reply(event, MessageFactory.error(runtime, runtime.t("usage.search", runtime.config().commands().prefix())));
            return;
        }
        if (!joinVoiceIfNeeded(event)) {
            return;
        }
        event.getChannel().sendMessageEmbeds(MessageFactory.simple(runtime, runtime.t("search.searching_title"), runtime.t("search.searching", args)))
                .queue(message -> runtime.music().search(event.getGuild(), "youtube", args, result -> {
                    if (!result.success()) {
                        message.editMessageEmbeds(MessageFactory.error(runtime, result.message())).setComponents().queue();
                        return;
                    }
                    String sessionId = runtime.searchSessions().create(event.getGuild(), event.getAuthor(), result.tracks(),
                            runtime.config().commands().componentTimeoutSeconds());
                    message.editMessageEmbeds(MessageFactory.simple(runtime, runtime.t("search.results_title"), runtime.t("search.choose_result")))
                            .setComponents(MessageFactory.searchMenu(runtime, sessionId, result.tracks()))
                            .queue(ignored -> ComponentTimeouts.schedule(runtime, message),
                                    error -> runtime.logEvent("Could not update prefix search response: " + error.getMessage()));
                }));
    }

    private void nowPlaying(MessageReceivedEvent event) {
        if (!requireMusicChannel(event)) {
            return;
        }
        event.getChannel().sendMessageEmbeds(MessageFactory.nowPlaying(runtime, event.getGuild()))
                .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue(message -> ComponentTimeouts.schedule(runtime, message),
                        error -> runtime.logEvent("Could not send now playing response: " + error.getMessage()));
    }

    private void queue(MessageReceivedEvent event) {
        if (requireMusicChannel(event)) {
            reply(event, MessageFactory.queue(runtime, event.getGuild()));
        }
    }

    private void skip(MessageReceivedEvent event) {
        if (!joinVoiceIfNeeded(event)) {
            return;
        }
        boolean skipped = runtime.music().get(event.getGuild()).scheduler().skip();
        if (!skipped) {
            reply(event, MessageFactory.error(runtime, runtime.t("player.nothing_playing")));
            return;
        }
        event.getChannel().sendMessageEmbeds(MessageFactory.nowPlaying(runtime, event.getGuild()))
                .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue(message -> ComponentTimeouts.schedule(runtime, message),
                        error -> runtime.logEvent("Could not send prefix skip response: " + error.getMessage()));
    }

    private void pause(MessageReceivedEvent event) {
        if (!joinVoiceIfNeeded(event) || !canManageMusic(event)) {
            return;
        }
        runtime.music().get(event.getGuild()).player().setPaused(true);
        reply(event, MessageFactory.simple(runtime, runtime.t("player.paused_title"), runtime.t("player.paused_body")));
    }

    private void resume(MessageReceivedEvent event) {
        if (!joinVoiceIfNeeded(event) || !canManageMusic(event)) {
            return;
        }
        runtime.music().get(event.getGuild()).player().setPaused(false);
        reply(event, MessageFactory.simple(runtime, runtime.t("player.resumed_title"), runtime.t("player.resumed_body")));
    }

    private void stop(MessageReceivedEvent event) {
        if (!requireMusicChannel(event) || !canManageMusic(event)) {
            return;
        }
        runtime.music().get(event.getGuild()).scheduler().stop();
        reply(event, MessageFactory.simple(runtime, runtime.t("player.stopped_title"), runtime.t("player.stopped_body")));
    }

    private void volume(MessageReceivedEvent event, String args) {
        if (!requireMusicChannel(event)) {
            return;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        if (args.isBlank()) {
            reply(event, MessageFactory.simple(runtime, runtime.t("volume.title"), runtime.t("volume.current", settings.volume())));
            return;
        }
        if ("+".equals(args) || "-".equals(args)) {
            if (!joinVoiceIfNeeded(event)) {
                return;
            }
            int change = "+".equals(args) ? 10 : -10;
            int volume = settings.adjustVolume(change);
            runtime.settingsStore().save();
            runtime.music().get(event.getGuild()).player().setVolume(volume);
            reply(event, MessageFactory.simple(runtime, runtime.t("volume.updated_title"), runtime.t("volume.updated", volume)));
            return;
        }
        if (!canManageMusic(event)) {
            return;
        }
        try {
            int volume = Math.max(0, Math.min(150, Integer.parseInt(args)));
            settings.volume(volume);
            runtime.settingsStore().save();
            runtime.music().get(event.getGuild()).player().setVolume(volume);
            reply(event, MessageFactory.simple(runtime, runtime.t("volume.updated_title"), runtime.t("volume.updated", volume)));
        } catch (NumberFormatException ignored) {
            reply(event, MessageFactory.error(runtime, runtime.t("volume.invalid")));
        }
    }

    private void loop(MessageReceivedEvent event, String args) {
        if (!requireMusicChannel(event) || !canManageMusic(event)) {
            return;
        }
        LoopMode mode = LoopMode.parse(args);
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        settings.loopMode(mode);
        runtime.settingsStore().save();
        runtime.music().get(event.getGuild()).scheduler().setLoopMode(mode);
        reply(event, MessageFactory.simple(runtime, runtime.t("loop.title"), runtime.t("loop.updated", runtime.i18n().loopModeLabel(mode))));
    }

    private void filter(MessageReceivedEvent event, String args) {
        if (!requireMusicChannel(event)) {
            return;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        if (args.isBlank()) {
            reply(event, MessageFactory.simple(runtime, runtime.t("filter.title"),
                    runtime.t("filter.current", settings.filterPreset().label())));
            return;
        }
        if (!FilterPreset.isSupported(args)) {
            reply(event, MessageFactory.error(runtime, runtime.t("filter.invalid", runtime.config().commands().prefix())));
            return;
        }
        if (!canManageMusic(event)) {
            return;
        }
        FilterPreset preset = FilterPreset.parse(args);
        settings.filterPreset(preset);
        runtime.settingsStore().save();
        runtime.music().get(event.getGuild()).applyFilterPreset(preset);
        reply(event, MessageFactory.simple(runtime, runtime.t("filter.title"), runtime.t("filter.updated", preset.label())));
    }

    private void shuffle(MessageReceivedEvent event) {
        if (!requireMusicChannel(event) || !canManageMusic(event)) {
            return;
        }
        int size = runtime.music().get(event.getGuild()).scheduler().shuffle();
        reply(event, MessageFactory.simple(runtime, runtime.t("shuffle.title"), runtime.t("shuffle.body", size)));
    }

    private void remove(MessageReceivedEvent event, String args) {
        if (!requireMusicChannel(event) || !canManageMusic(event)) {
            return;
        }
        try {
            int position = Integer.parseInt(args);
            boolean removed = runtime.music().get(event.getGuild()).scheduler().remove(position);
            reply(event, removed
                    ? MessageFactory.simple(runtime, runtime.t("remove.title"), runtime.t("remove.body", position))
                    : MessageFactory.error(runtime, runtime.t("remove.not_found")));
        } catch (NumberFormatException ignored) {
            reply(event, MessageFactory.error(runtime, runtime.t("usage.remove", runtime.config().commands().prefix())));
        }
    }

    private void settings(MessageReceivedEvent event, String args) {
        if (!requireMusicChannel(event)) {
            return;
        }
        String[] parts = args.split("\\s+", 2);
        String action = parts.length == 0 ? "view" : parts[0].toLowerCase(Locale.ROOT);
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        switch (action) {
            case "", "view" -> reply(event, MessageFactory.simple(runtime, runtime.t("settings.title"), describeSettings(event)));
            case "set-text" -> {
                if (!canAdmin(event)) return;
                settings.textChannelId(event.getChannel().getIdLong());
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.text_locked_title"), runtime.t("settings.text_locked_here")));
            }
            case "clear-text" -> {
                if (!canAdmin(event)) return;
                settings.textChannelId(0);
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.text_cleared_title"), runtime.t("settings.text_cleared")));
            }
            case "set-voice" -> {
                if (!canAdmin(event)) return;
                VoiceChannel channel = firstMentionedVoice(event);
                if (channel == null) {
                    reply(event, MessageFactory.error(runtime, runtime.t("usage.settings_set_voice")));
                    return;
                }
                settings.voiceChannelId(channel.getIdLong());
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.voice_locked_title"), runtime.t("settings.voice_locked", channel.getAsMention())));
            }
            case "clear-voice" -> {
                if (!canAdmin(event)) return;
                settings.voiceChannelId(0);
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.voice_cleared_title"), runtime.t("settings.voice_cleared")));
            }
            case "set-dj" -> {
                if (!canAdmin(event)) return;
                Role role = event.getMessage().getMentions().getRoles().stream().findFirst().orElse(null);
                if (role == null) {
                    reply(event, MessageFactory.error(runtime, runtime.t("usage.settings_set_dj")));
                    return;
                }
                settings.djRoleId(role.getIdLong());
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.dj_set_title"), runtime.t("settings.dj_set", role.getAsMention())));
            }
            case "clear-dj" -> {
                if (!canAdmin(event)) return;
                settings.djRoleId(0);
                runtime.settingsStore().save();
                reply(event, MessageFactory.simple(runtime, runtime.t("settings.dj_cleared_title"), runtime.t("settings.dj_cleared")));
            }
            default -> reply(event, MessageFactory.error(runtime, runtime.t("usage.settings")));
        }
    }

    private void help(MessageReceivedEvent event) {
        String prefix = runtime.config().commands().prefix();
        String text = runtime.t("help.prefix_body", prefix, runtime.config().commands().mode());
        reply(event, MessageFactory.simple(runtime, runtime.t("help.title"), text));
    }

    private boolean requireMusicChannel(MessageReceivedEvent event) {
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        if (settings.textChannelId() > 0 && event.getChannel().getIdLong() != settings.textChannelId()) {
            reply(event, MessageFactory.error(runtime, runtime.t("error.music_channel_locked", "<#" + settings.textChannelId() + ">")));
            return false;
        }
        return true;
    }

    private boolean joinVoiceIfNeeded(MessageReceivedEvent event) {
        if (!requireMusicChannel(event)) {
            return false;
        }
        Guild guild = event.getGuild();
        Member member = event.getMember();
        GuildVoiceState voice = member == null ? null : member.getVoiceState();
        if (voice == null || !voice.inAudioChannel() || voice.isDeafened()) {
            reply(event, MessageFactory.error(runtime, runtime.t("error.join_voice_first")));
            return false;
        }
        AudioChannel userChannel = voice.getChannel();
        GuildSettings settings = runtime.settingsStore().get(guild.getIdLong());
        if (settings.voiceChannelId() > 0 && userChannel.getIdLong() != settings.voiceChannelId()) {
            reply(event, MessageFactory.error(runtime, runtime.t("error.voice_channel_locked", "<#" + settings.voiceChannelId() + ">")));
            return false;
        }
        AudioChannel botChannel = guild.getSelfMember().getVoiceState().getChannel();
        if (botChannel != null && botChannel.getIdLong() != userChannel.getIdLong()) {
            reply(event, MessageFactory.error(runtime, runtime.t("error.already_active", botChannel.getAsMention())));
            return false;
        }
        if (botChannel == null) {
            guild.getAudioManager().openAudioConnection(userChannel);
        }
        runtime.music().get(guild);
        return true;
    }

    private boolean canManageMusic(MessageReceivedEvent event) {
        Member member = event.getMember();
        if (member == null) {
            return false;
        }
        if (runtime.isOwner(event.getAuthor().getIdLong()) || member.hasPermission(Permission.MANAGE_SERVER)) {
            return true;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        Role role = settings.djRoleId() > 0 ? event.getGuild().getRoleById(settings.djRoleId()) : null;
        if (role != null && member.getRoles().contains(role)) {
            return true;
        }
        reply(event, MessageFactory.error(runtime, runtime.t("error.dj_required")));
        return false;
    }

    private boolean canAdmin(MessageReceivedEvent event) {
        Member member = event.getMember();
        if (member != null && (runtime.isOwner(event.getAuthor().getIdLong()) || member.hasPermission(Permission.MANAGE_SERVER))) {
            return true;
        }
        reply(event, MessageFactory.error(runtime, runtime.t("error.admin_required")));
        return false;
    }

    private String resolvePrefix(String content, MessageReceivedEvent event) {
        String prefix = runtime.config().commands().prefix();
        if (content.startsWith(prefix)) {
            return prefix;
        }
        if (!runtime.config().commands().mentionPrefix()) {
            return null;
        }
        String id = event.getJDA().getSelfUser().getId();
        String normalMention = "<@" + id + ">";
        String nicknameMention = "<@!" + id + ">";
        if (content.startsWith(normalMention)) {
            return normalMention;
        }
        return content.startsWith(nicknameMention) ? nicknameMention : null;
    }

    private VoiceChannel firstMentionedVoice(MessageReceivedEvent event) {
        for (GuildChannel channel : event.getMessage().getMentions().getChannels()) {
            if (channel instanceof VoiceChannel voiceChannel) {
                return voiceChannel;
            }
        }
        return null;
    }

    private String describeSettings(MessageReceivedEvent event) {
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        String text = settings.textChannelId() > 0 ? "<#" + settings.textChannelId() + ">" : runtime.t("generic.any");
        String voice = settings.voiceChannelId() > 0 ? "<#" + settings.voiceChannelId() + ">" : runtime.t("generic.any");
        String dj = settings.djRoleId() > 0 ? "<@&" + settings.djRoleId() + ">" : runtime.t("generic.not_set");
        return runtime.t("settings.prefix_view_body", text, voice, dj, settings.volume(),
                runtime.i18n().loopModeLabel(settings.loopMode()), runtime.config().commands().mode(),
                settings.filterPreset().label());
    }

    private void reply(MessageReceivedEvent event, net.dv8tion.jda.api.entities.MessageEmbed embed) {
        event.getChannel().sendMessageEmbeds(embed).queue();
    }
}
