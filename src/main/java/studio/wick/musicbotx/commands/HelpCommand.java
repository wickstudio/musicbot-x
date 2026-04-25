package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class HelpCommand implements SlashCommand {
    private final BotRuntime runtime;

    public HelpCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("help", runtime.t("commands.help.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        String message = runtime.t("help.slash_body", runtime.config().bot().supportServer(), runtime.config().bot().github());
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("help.title"), message)).setEphemeral(true).queue();
    }
}
