package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.unions.GuildChannelUnion;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.interactions.commands.build.SubcommandData;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;
import studio.wick.musicbotx.settings.GuildSettings;

public final class SettingsCommand implements SlashCommand {
    private final BotRuntime runtime;

    public SettingsCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("settings", runtime.t("commands.settings.description"))
                .addSubcommands(
                        new SubcommandData("view", runtime.t("commands.settings.view")),
                        new SubcommandData("set-text", runtime.t("commands.settings.set_text"))
                                .addOptions(new OptionData(OptionType.CHANNEL, "channel", runtime.t("commands.settings.text_channel"), true)
                                        .setChannelTypes(ChannelType.TEXT)),
                        new SubcommandData("clear-text", runtime.t("commands.settings.clear_text")),
                        new SubcommandData("set-voice", runtime.t("commands.settings.set_voice"))
                                .addOptions(new OptionData(OptionType.CHANNEL, "channel", runtime.t("commands.settings.voice_channel"), true)
                                        .setChannelTypes(ChannelType.VOICE)),
                        new SubcommandData("clear-voice", runtime.t("commands.settings.clear_voice")),
                        new SubcommandData("set-dj", runtime.t("commands.settings.set_dj"))
                                .addOption(OptionType.ROLE, "role", runtime.t("commands.settings.dj_role"), true),
                        new SubcommandData("clear-dj", runtime.t("commands.settings.clear_dj"))
                );
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireGuild(event, runtime)) {
            return;
        }
        String subcommand = event.getSubcommandName();
        if ("view".equals(subcommand)) {
            event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.title"), describe(event))).queue();
            return;
        }
        if (!CommandSupport.canAdmin(event, runtime)) {
            return;
        }

        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        switch (subcommand == null ? "" : subcommand) {
            case "set-text" -> {
                GuildChannelUnion channel = event.getOption("channel", OptionMapping::getAsChannel);
                settings.textChannelId(channel.getIdLong());
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.text_locked_title"), runtime.t("settings.text_locked", channel.getAsMention()))).queue();
            }
            case "clear-text" -> {
                settings.textChannelId(0);
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.text_cleared_title"), runtime.t("settings.text_cleared"))).queue();
            }
            case "set-voice" -> {
                GuildChannelUnion channel = event.getOption("channel", OptionMapping::getAsChannel);
                settings.voiceChannelId(channel.getIdLong());
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.voice_locked_title"), runtime.t("settings.voice_locked", channel.getAsMention()))).queue();
            }
            case "clear-voice" -> {
                settings.voiceChannelId(0);
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.voice_cleared_title"), runtime.t("settings.voice_cleared"))).queue();
            }
            case "set-dj" -> {
                Role role = event.getOption("role", OptionMapping::getAsRole);
                settings.djRoleId(role.getIdLong());
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.dj_set_title"), runtime.t("settings.dj_set", role.getAsMention()))).queue();
            }
            case "clear-dj" -> {
                settings.djRoleId(0);
                runtime.settingsStore().save();
                event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("settings.dj_cleared_title"), runtime.t("settings.dj_cleared"))).queue();
            }
            default -> event.replyEmbeds(MessageFactory.error(runtime, runtime.t("settings.unknown_action"))).setEphemeral(true).queue();
        }
    }

    private String describe(SlashCommandInteractionEvent event) {
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        String text = settings.textChannelId() > 0 ? "<#" + settings.textChannelId() + ">" : runtime.t("generic.any");
        String voice = settings.voiceChannelId() > 0 ? "<#" + settings.voiceChannelId() + ">" : runtime.t("generic.any");
        String dj = settings.djRoleId() > 0 ? "<@&" + settings.djRoleId() + ">" : runtime.t("generic.not_set");
        return runtime.t("settings.view_body", text, voice, dj, settings.volume(),
                runtime.i18n().loopModeLabel(settings.loopMode()), settings.filterPreset().label());
    }
}
