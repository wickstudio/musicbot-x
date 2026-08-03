package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.ComponentTimeouts;
import studio.wick.musicbotx.discord.MessageFactory;

public final class NowPlayingCommand implements SlashCommand {
    private final BotRuntime runtime;

    public NowPlayingCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("nowplaying", runtime.t("commands.nowplaying.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime)) {
            return;
        }
        event.replyEmbeds(MessageFactory.nowPlaying(runtime, event.getGuild()))
                .addComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue(hook -> ComponentTimeouts.scheduleOriginal(runtime, hook),
                        error -> runtime.logEvent("Could not send now playing response: " + error.getMessage()));
    }
}
