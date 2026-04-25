package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;
import studio.wick.musicbotx.settings.GuildSettings;
import studio.wick.musicbotx.settings.LoopMode;

public final class LoopCommand implements SlashCommand {
    private final BotRuntime runtime;

    public LoopCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("loop", runtime.t("commands.loop.description"))
                .addOptions(new OptionData(OptionType.STRING, "mode", runtime.t("commands.loop.option_mode"), true)
                        .addChoice(runtime.t("loop.off"), "OFF")
                        .addChoice(runtime.t("loop.track"), "TRACK")
                        .addChoice(runtime.t("loop.queue"), "QUEUE"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        OptionMapping modeOption = event.getOption("mode");
        LoopMode mode = LoopMode.parse(modeOption == null ? "OFF" : modeOption.getAsString());
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        settings.loopMode(mode);
        runtime.settingsStore().save();
        runtime.music().get(event.getGuild()).scheduler().setLoopMode(mode);
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("loop.title"), runtime.t("loop.updated", runtime.i18n().loopModeLabel(mode)))).queue();
    }
}
