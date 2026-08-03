package studio.wick.musicbotx.commands;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.discord.MessageFactory;

public final class CommandRegistry {
    private static final Logger log = LoggerFactory.getLogger(CommandRegistry.class);

    private final BotRuntime runtime;
    private final Map<String, SlashCommand> commands = new LinkedHashMap<>();

    public CommandRegistry(BotRuntime runtime) {
        this.runtime = runtime;
        register(new PlayCommand(runtime));
        register(new SearchCommand(runtime));
        register(new NowPlayingCommand(runtime));
        register(new QueueCommand(runtime));
        register(new SkipCommand(runtime));
        register(new PauseCommand(runtime));
        register(new ResumeCommand(runtime));
        register(new StopCommand(runtime));
        register(new VolumeCommand(runtime));
        register(new FilterCommand(runtime));
        register(new ShuffleCommand(runtime));
        register(new LoopCommand(runtime));
        register(new RemoveCommand(runtime));
        register(new SettingsCommand(runtime));
        register(new HelpCommand(runtime));
    }

    public void upsert(JDA jda) {
        upsert(jda, false);
    }

    public void upsert(JDA jda, boolean force) {
        if (!runtime.config().commands().slashEnabled()) {
            runtime.logEvent("Slash commands are disabled by config.");
            return;
        }
        if (!force && !runtime.config().commands().autoRegisterSlashCommands()) {
            runtime.logEvent("Slash command auto-registration is disabled by config.");
            return;
        }
        List<CommandData> data = commands.values().stream().map(SlashCommand::data).toList();
        List<Long> guildIds = runtime.config().discord().commandGuildIds();
        if (guildIds.isEmpty()) {
            jda.updateCommands().addCommands(data).queue(
                    ignored -> runtime.logEvent("Global slash commands updated."),
                    error -> log.warn("Failed to update global slash commands", error));
            return;
        }

        for (long guildId : guildIds) {
            Guild guild = jda.getGuildById(guildId);
            if (guild == null) {
                log.warn("Configured command guild {} is not available to this bot.", guildId);
                continue;
            }
            guild.updateCommands().addCommands(data).queue(
                    ignored -> runtime.logEvent("Slash commands updated for " + guild.getName() + "."),
                    error -> log.warn("Failed to update guild slash commands for {}", guildId, error));
        }
    }

    public void handle(SlashCommandInteractionEvent event) {
        SlashCommand command = commands.get(event.getName());
        if (command == null) {
            event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.unknown_command"))).setEphemeral(true).queue();
            return;
        }
        command.handle(event);
    }

    public Collection<SlashCommand> all() {
        return commands.values();
    }

    public boolean hasCommand(String name) {
        return commands.containsKey(name);
    }

    private void register(SlashCommand command) {
        commands.put(command.data().getName(), command);
    }
}
