package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class StopCommand implements SlashCommand {
    private final BotRuntime runtime;

    public StopCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("stop", runtime.t("commands.stop.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        runtime.music().get(event.getGuild()).scheduler().stop();
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("player.stopped_title"), runtime.t("player.stopped_body"))).queue();
    }
}
