package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class PauseCommand implements SlashCommand {
    private final BotRuntime runtime;

    public PauseCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("pause", runtime.t("commands.pause.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.joinVoiceIfNeeded(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        runtime.music().get(event.getGuild()).player().setPaused(true);
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("player.paused_title"), runtime.t("player.paused_body"))).queue();
    }
}
