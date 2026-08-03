package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.ComponentTimeouts;
import studio.wick.musicbotx.discord.MessageFactory;

public final class SkipCommand implements SlashCommand {
    private final BotRuntime runtime;

    public SkipCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("skip", runtime.t("commands.skip.description"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.joinVoiceIfNeeded(event, runtime)) {
            return;
        }
        boolean skipped = runtime.music().get(event.getGuild()).scheduler().skip();
        if (!skipped) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("player.nothing_playing"))).setEphemeral(true).queue();
            return;
        }
        event.replyEmbeds(MessageFactory.nowPlaying(runtime, event.getGuild()))
                .addComponents(MessageFactory.playerControls(runtime, runtime.music().snapshot(event.getGuild()).paused()),
                        MessageFactory.volumeControls(runtime))
                .queue(hook -> ComponentTimeouts.scheduleOriginal(runtime, hook),
                        error -> runtime.logEvent("Could not send skip response: " + error.getMessage()));
    }
}
