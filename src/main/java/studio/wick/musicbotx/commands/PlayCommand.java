package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.ComponentTimeouts;
import studio.wick.musicbotx.discord.MessageFactory;

public final class PlayCommand implements SlashCommand {
    private final BotRuntime runtime;

    public PlayCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("play", runtime.t("commands.play.description"))
                .addOption(OptionType.STRING, "query", runtime.t("commands.play.option_query"), true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.joinVoiceIfNeeded(event, runtime)) {
            return;
        }
        OptionMapping option = event.getOption("query");
        String query = option == null ? "" : option.getAsString();
        event.deferReply().queue(hook -> runtime.music().loadAndQueue(event.getGuild(), event.getMember(), query, false, report -> {
            if (!report.success()) {
                hook.editOriginalEmbeds(MessageFactory.error(runtime, report.details())).queue();
                return;
            }
            hook.editOriginalEmbeds(MessageFactory.loadResult(runtime, report))
                    .setComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                            MessageFactory.volumeControls(runtime))
                    .queue(success -> ComponentTimeouts.scheduleOriginal(runtime, hook),
                            error -> runtime.logEvent("Could not update play response: " + error.getMessage()));
        }));
    }
}
