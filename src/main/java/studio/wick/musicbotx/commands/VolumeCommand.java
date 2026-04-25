package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;
import studio.wick.musicbotx.settings.GuildSettings;

public final class VolumeCommand implements SlashCommand {
    private final BotRuntime runtime;

    public VolumeCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("volume", runtime.t("commands.volume.description"))
                .addOption(OptionType.INTEGER, "amount", runtime.t("commands.volume.option_amount"), false);
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime)) {
            return;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        OptionMapping amount = event.getOption("amount");
        if (amount == null) {
            event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("volume.title"), runtime.t("volume.current", settings.volume()))).queue();
            return;
        }
        if (!CommandSupport.canManageMusic(event, runtime)) {
            return;
        }
        int volume = Math.max(0, Math.min(150, amount.getAsInt()));
        settings.volume(volume);
        runtime.settingsStore().save();
        runtime.music().get(event.getGuild()).player().setVolume(volume);
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("volume.updated_title"), runtime.t("volume.updated", volume))).queue();
    }
}
