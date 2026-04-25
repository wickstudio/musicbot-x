package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.GuildVoiceState;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.middleman.AudioChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;
import studio.wick.musicbotx.settings.GuildSettings;

final class CommandSupport {
    private CommandSupport() {
    }

    static boolean requireGuild(SlashCommandInteractionEvent event, BotRuntime runtime) {
        if (event.getGuild() != null && event.getMember() != null) {
            return true;
        }
        event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.guild_only_command")))
                .setEphemeral(true).queue();
        return false;
    }

    static boolean requireMusicChannel(SlashCommandInteractionEvent event, BotRuntime runtime) {
        if (!requireGuild(event, runtime)) {
            return false;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        long textChannelId = settings.textChannelId();
        if (textChannelId > 0 && event.getChannelIdLong() != textChannelId) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.music_channel_locked", "<#" + textChannelId + ">")))
                    .setEphemeral(true).queue();
            return false;
        }
        return true;
    }

    static boolean joinVoiceIfNeeded(SlashCommandInteractionEvent event, BotRuntime runtime) {
        if (!requireMusicChannel(event, runtime)) {
            return false;
        }
        Guild guild = event.getGuild();
        Member member = event.getMember();
        GuildVoiceState userVoice = member.getVoiceState();
        if (userVoice == null || !userVoice.inAudioChannel() || userVoice.isDeafened()) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.join_voice_first")))
                    .setEphemeral(true).queue();
            return false;
        }

        AudioChannel userChannel = userVoice.getChannel();
        GuildSettings settings = runtime.settingsStore().get(guild.getIdLong());
        long configuredVoice = settings.voiceChannelId();
        if (configuredVoice > 0 && userChannel.getIdLong() != configuredVoice) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.voice_channel_locked", "<#" + configuredVoice + ">")))
                    .setEphemeral(true).queue();
            return false;
        }

        AudioChannel botChannel = guild.getSelfMember().getVoiceState().getChannel();
        if (botChannel != null && botChannel.getIdLong() != userChannel.getIdLong()) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.already_active", botChannel.getAsMention())))
                    .setEphemeral(true).queue();
            return false;
        }
        if (botChannel == null) {
            guild.getAudioManager().openAudioConnection(userChannel);
        }
        runtime.music().get(guild);
        return true;
    }

    static boolean canManageMusic(SlashCommandInteractionEvent event, BotRuntime runtime) {
        if (!requireGuild(event, runtime)) {
            return false;
        }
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

    static boolean canAdmin(SlashCommandInteractionEvent event, BotRuntime runtime) {
        if (!requireGuild(event, runtime)) {
            return false;
        }
        if (runtime.isOwner(event.getUser().getIdLong()) || event.getMember().hasPermission(Permission.MANAGE_SERVER)) {
            return true;
        }
        event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.admin_required")))
                .setEphemeral(true).queue();
        return false;
    }
}
