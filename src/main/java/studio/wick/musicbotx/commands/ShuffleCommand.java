package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class ShuffleCommand implements SlashCommand {
    private final BotRuntime runtime;

    public ShuffleCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("shuffle", runtime.t("commands.shuffle.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        int size = runtime.music().get(event.getGuild()).scheduler().shuffle();
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("shuffle.title"), runtime.t("shuffle.body", size))).queue();
    }
}
