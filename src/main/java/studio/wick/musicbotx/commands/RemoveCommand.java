package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class RemoveCommand implements SlashCommand {
    private final BotRuntime runtime;

    public RemoveCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("remove", runtime.t("commands.remove.description"))
                .addOption(OptionType.INTEGER, "position", runtime.t("commands.remove.option_position"), true);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime) || !CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        OptionMapping option = event.getOption("position");
        int position = option == null ? -1 : option.getAsInt();
        boolean removed = runtime.music().get(event.getGuild()).scheduler().remove(position);
        event.replyEmbeds(removed
                ? MessageFactory.simple(runtime, runtime.t("remove.title"), runtime.t("remove.body", position))
                : MessageFactory.error(runtime, runtime.t("remove.not_found"))).queue();
    }
}
