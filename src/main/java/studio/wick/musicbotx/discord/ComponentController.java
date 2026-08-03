package studio.wick.musicbotx.discord;

import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.audio.LoadReport;
import studio.wick.musicbotx.settings.GuildSettings;

public final class ComponentController {
    private ComponentController() {
    }

    public static void handleButton(BotRuntime runtime, ButtonInteractionEvent event) {
        String id = event.getComponentId();
        if (!id.startsWith(CustomIds.PREFIX + ":")) {
            return;
        }
        if (!ensureGuild(event, runtime) || !ensureVoice(event, runtime)) {
            return;
        }

        Guild guild = event.getGuild();
        switch (id) {
            case CustomIds.PAUSE -> {
                if (!canManage(event, runtime)) {
                    return;
                }
                runtime.music().get(guild).player().setPaused(true);
                event.editMessageEmbeds(MessageFactory.nowPlaying(runtime, guild))
                        .setComponents(MessageFactory.playerControls(runtime, true), MessageFactory.volumeControls(runtime)).queue();
            }
            case CustomIds.RESUME -> {
                if (!canManage(event, runtime)) {
                    return;
                }
                runtime.music().get(guild).player().setPaused(false);
                event.editMessageEmbeds(MessageFactory.nowPlaying(runtime, guild))
                        .setComponents(MessageFactory.playerControls(runtime, false), MessageFactory.volumeControls(runtime)).queue();
            }
            case CustomIds.SKIP -> {
                runtime.music().get(guild).scheduler().skip();
                event.editMessageEmbeds(MessageFactory.nowPlaying(runtime, guild))
                        .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(guild).paused()),
                                MessageFactory.volumeControls(runtime)).queue();
            }
            case CustomIds.STOP -> {
                if (!canManage(event, runtime)) {
                    return;
                }
                runtime.music().get(guild).scheduler().stop();
                event.editMessageEmbeds(MessageFactory.simple(runtime, runtime.t("player.stopped_title"), runtime.t("player.stopped_body")))
                        .setComponents().queue();
            }
            case CustomIds.QUEUE -> event.replyEmbeds(MessageFactory.queue(runtime, guild)).setEphemeral(true).queue();
            case CustomIds.VOLUME_DOWN -> adjustVolume(event, runtime, -10);
            case CustomIds.VOLUME_UP -> adjustVolume(event, runtime, 10);
            default -> event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.unknown_control"))).setEphemeral(true).queue();
        }
    }

    public static void handleSearchSelect(BotRuntime runtime, StringSelectInteractionEvent event) {
        String id = event.getComponentId();
        if (!id.startsWith(CustomIds.SEARCH)) {
            return;
        }
        if (!ensureGuild(event, runtime) || !ensureVoice(event, runtime)) {
            return;
        }

        String sessionId = id.substring(CustomIds.SEARCH.length());
        SearchSessionStore.SearchSession session = runtime.searchSessions().get(sessionId).orElse(null);
        if (session == null) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("search.expired")))
                    .setEphemeral(true).queue();
            return;
        }
        if (session.userId() != event.getUser().getIdLong() || session.guildId() != event.getGuild().getIdLong()) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("search.wrong_user")))
                    .setEphemeral(true).queue();
            return;
        }

        if (event.getValues().isEmpty()) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("search.none_selected"))).setEphemeral(true).queue();
            return;
        }

        int index;
        try {
            index = Integer.parseInt(event.getValues().get(0));
        } catch (NumberFormatException ex) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("search.invalid_selection"))).setEphemeral(true).queue();
            return;
        }
        if (index < 0 || index >= session.tracks().size()) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("search.invalid_selection"))).setEphemeral(true).queue();
            return;
        }

        AudioTrack selected = session.tracks().get(index).makeClone();
        LoadReport report = runtime.music().queueTrack(event.getGuild(), event.getMember(), selected, selected.getInfo().uri, false);
        runtime.searchSessions().remove(sessionId);
        if (!report.success()) {
            event.editMessageEmbeds(MessageFactory.error(runtime, report.details())).setComponents().queue();
            return;
        }
        event.editMessageEmbeds(MessageFactory.loadResult(runtime, report))
                .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue(hook -> ComponentTimeouts.scheduleOriginal(runtime, hook),
                        error -> runtime.logEvent("Could not update selected track response: " + error.getMessage()));
    }

    private static boolean ensureGuild(ButtonInteractionEvent event, BotRuntime runtime) {
        if (event.getGuild() != null && event.getMember() != null) {
            return true;
        }
        event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.guild_only_control")))
                .setEphemeral(true).queue();
        return false;
    }

    private static boolean ensureGuild(StringSelectInteractionEvent event, BotRuntime runtime) {
        if (event.getGuild() != null && event.getMember() != null) {
            return true;
        }
        event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.guild_only_menu")))
                .setEphemeral(true).queue();
        return false;
    }

    private static boolean ensureVoice(ButtonInteractionEvent event, BotRuntime runtime) {
        return ensureVoice(event.getGuild(), event.getMember(), runtime, message ->
                event.replyEmbeds(MessageFactory.error(runtime, message)).setEphemeral(true).queue());
    }

    private static boolean ensureVoice(StringSelectInteractionEvent event, BotRuntime runtime) {
        return ensureVoice(event.getGuild(), event.getMember(), runtime, message ->
                event.replyEmbeds(MessageFactory.error(runtime, message)).setEphemeral(true).queue());
    }

    private static boolean ensureVoice(Guild guild, Member member, BotRuntime runtime, java.util.function.Consumer<String> error) {
        GuildVoiceState voiceState = member.getVoiceState();
        if (voiceState == null || !voiceState.inAudioChannel()) {
            error.accept(runtime.t("error.join_active_voice"));
            return false;
        }
        AudioChannel userChannel = voiceState.getChannel();
        AudioChannel botChannel = guild.getSelfMember().getVoiceState().getChannel();
        if (botChannel != null && botChannel.getIdLong() != userChannel.getIdLong()) {
            error.accept(runtime.t("error.already_active", botChannel.getAsMention()));
            return false;
        }
        if (botChannel == null) {
            guild.getAudioManager().openAudioConnection(userChannel);
        }
        runtime.music().get(guild);
        return true;
    }

    private static boolean canManage(ButtonInteractionEvent event, BotRuntime runtime) {
        Member member = event.getMember();
        if (runtime.isOwner(event.getUser().getIdLong()) || member.hasPermission(Permission.MANAGE_SERVER)) {
            return true;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        Role role = settings.djRoleId() > 0 ? event.getGuild().getRoleById(settings.djRoleId()) : null;
        if (role != null && member.getRoles().contains(role)) {
            return true;
        }
        event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.dj_required")))
                .setEphemeral(true).queue();
        return false;
    }

    private static void adjustVolume(ButtonInteractionEvent event, BotRuntime runtime, int change) {
        Guild guild = event.getGuild();
        GuildSettings settings = runtime.settingsStore().get(guild.getIdLong());
        int volume = settings.adjustVolume(change);
        runtime.settingsStore().save();
        runtime.music().get(guild).player().setVolume(volume);
        event.editMessageEmbeds(MessageFactory.nowPlaying(runtime, guild))
                .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(guild).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue();
    }
}
