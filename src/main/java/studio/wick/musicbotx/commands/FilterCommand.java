package studio.wick.musicbotx.commands;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;
import studio.wick.musicbotx.settings.FilterPreset;
import studio.wick.musicbotx.settings.GuildSettings;

public final class FilterCommand implements SlashCommand {
    private final BotRuntime runtime;

    public FilterCommand(BotRuntime runtime) {
        this.runtime = runtime;
    }

    @Override
    public CommandData data() {
        return Commands.slash("filter", runtime.t("commands.filter.description"))
                .addOptions(new OptionData(OptionType.STRING, "preset", runtime.t("commands.filter.option_preset"), false)
                        .addChoice("Off", FilterPreset.OFF.name())
                        .addChoice("Bass Boost", FilterPreset.BASS_BOOST.name())
                        .addChoice("Equalizer", FilterPreset.EQUALIZER.name())
                        .addChoice("Karaoke", FilterPreset.KARAOKE.name())
                        .addChoice("Nightcore", FilterPreset.NIGHTCORE.name()));
    }

    @Override
    public void handle(SlashCommandInteractionEvent event) {
        if (!CommandSupport.requireMusicChannel(event, runtime)) {
            return;
        }
        GuildSettings settings = runtime.settingsStore().get(event.getGuild().getIdLong());
        OptionMapping option = event.getOption("preset");
        if (option == null) {
            event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("filter.title"),
                    runtime.t("filter.current", settings.filterPreset().label()))).queue();
            return;
        }
        if (!CommandSupport.canManageMusic(event, runtime)) {
            return;
        }

        FilterPreset preset = FilterPreset.parse(option.getAsString());
        settings.filterPreset(preset);
        runtime.settingsStore().save();
        runtime.music().get(event.getGuild()).applyFilterPreset(preset);
        event.replyEmbeds(MessageFactory.simple(runtime, runtime.t("filter.title"),
                runtime.t("filter.updated", preset.label()))).queue();
    }
}
