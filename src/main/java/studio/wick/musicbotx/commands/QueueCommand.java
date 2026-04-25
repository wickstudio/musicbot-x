package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class QueueCommand implements SlashCommand {
    private final BotRuntime runtime;

    public QueueCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("queue", runtime.t("commands.queue.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime)) {
            return;
        }
        event.replyEmbeds(MessageFactory.queue(runtime, event.getGuild())).queue();
    }
}
