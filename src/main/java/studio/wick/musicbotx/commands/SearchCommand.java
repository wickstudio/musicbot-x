package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.ComponentTimeouts;
import studio.wick.musicbotx.discord.MessageFactory;

public final class SearchCommand implements SlashCommand {
    private final BotRuntime runtime;

    public SearchCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("search", runtime.t("commands.search.description"))
                .addOptions(new OptionData(OptionType.STRING, "query", runtime.t("commands.search.option_query"), true))
                .addOptions(new OptionData(OptionType.STRING, "source", runtime.t("commands.search.option_source"), false)
                        .addChoice("YouTube", "youtube")
                        .addChoice("SoundCloud", "soundcloud"));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.joinVoiceIfNeeded(event, runtime)) {
            return;
        }
        String query = event.getOption("query", OptionMapping::getAsString);
        OptionMapping sourceOption = event.getOption("source");
        String source = sourceOption == null ? "youtube" : sourceOption.getAsString();

        event.deferReply().queue(hook -> runtime.music().search(event.getGuild(), source, query, result -> {
            if (!result.success()) {
                hook.editOriginalEmbeds(MessageFactory.error(runtime, result.message())).queue();
                return;
            }
            String sessionId = runtime.searchSessions().create(event.getGuild(), event.getUser(), result.tracks(),
                    runtime.config().commands().componentTimeoutSeconds());
            hook.editOriginalEmbeds(MessageFactory.simple(runtime, runtime.t("search.results_title"), runtime.t("search.choose_result")))
                    .setComponents(MessageFactory.searchMenu(runtime, sessionId, result.tracks()))
                    .queue(success -> ComponentTimeouts.scheduleOriginal(runtime, hook),
                            error -> runtime.logEvent("Could not update search response: " + error.getMessage()));
        }));
    }
}
