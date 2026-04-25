package studio.wick.musicbotx.discord;

import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.BotRuntime;

public final class DiscordEventListener extends ListenerAdapter {
    private static final Logger log = LoggerFactory.getLogger(DiscordEventListener.class);

    private final BotRuntime runtime;
    private final PrefixCommandDispatcher prefixCommands;

    public DiscordEventListener(BotRuntime runtime) {
        this.runtime = runtime;
        this.prefixCommands = new PrefixCommandDispatcher(runtime);
    }

    @Override
    public void onReady(@NotNull ReadyEvent event) {
        runtime.logEvent("Gateway ready as " + event.getJDA().getSelfUser().getAsTag() + ".");
        runtime.commands().upsert(event.getJDA());
    }

    @Override
    public void onGuildJoin(@NotNull GuildJoinEvent event) {
        runtime.logEvent("Joined guild: " + event.getGuild().getName());
        runtime.commands().upsert(event.getJDA());
    }

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        try {
            if (!runtime.config().commands().slashEnabled()) {
                event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.slash_disabled")))
                        .setEphemeral(true).queue();
                return;
            }
            runtime.commands().handle(event);
        } catch (Exception ex) {
            log.warn("Command {} failed", event.getName(), ex);
            if (!event.isAcknowledged()) {
                event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.command_failed")))
                        .setEphemeral(true).queue();
            } else {
                event.getHook().sendMessageEmbeds(MessageFactory.error(runtime, runtime.t("error.command_failed")))
                        .setEphemeral(true).queue();
            }
        }
    }

    @Override
    public void onMessageReceived(@NotNull MessageReceivedEvent event) {
        try {
            prefixCommands.handle(event);
        } catch (Exception ex) {
            log.warn("Prefix command failed", ex);
        }
    }

    @Override
    public void onButtonInteraction(@NotNull ButtonInteractionEvent event) {
        try {
            ComponentController.handleButton(runtime, event);
        } catch (Exception ex) {
            log.warn("Button interaction failed: {}", event.getComponentId(), ex);
            if (!event.isAcknowledged()) {
                event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.control_failed")))
                        .setEphemeral(true).queue();
            }
        }
    }

    @Override
    public void onStringSelectInteraction(@NotNull StringSelectInteractionEvent event) {
        try {
            ComponentController.handleSearchSelect(runtime, event);
        } catch (Exception ex) {
            log.warn("Select menu interaction failed: {}", event.getComponentId(), ex);
            if (!event.isAcknowledged()) {
                event.replyEmbeds(MessageFactory.error(runtime, runtime.t("error.menu_failed")))
                        .setEphemeral(true).queue();
            }
        }
    }
}
