package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class ResumeCommand implements SlashCommand {
    private final BotRuntime runtime;

    public ResumeCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("resume", runtime.t("commands.resume.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.joinVoiceIfNeeded(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        runtime.music().get(event.getGuild()).player().setPaused(false);
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("player.resumed_title"), runtime.t("player.resumed_body"))).queue();
    }
}
