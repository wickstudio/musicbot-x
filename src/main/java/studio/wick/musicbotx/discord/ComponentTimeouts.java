package studio.wick.musicbotx.discord;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.dv8tion.jda.api.components.Component;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.interactions.InteractionHook;
import studio.wick.musicbotx.BotRuntime;

public final class ComponentTimeouts {
    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "musicbotx-component-timeouts");
        thread.setDaemon(true);
        return thread;
    });

    private ComponentTimeouts() {
    }

    public static void schedule(BotRuntime runtime, Message message) {
        int timeout = runtime.config().commands().componentTimeoutSeconds();
        if (timeout <= 0) {
            return;
        }
        EXECUTOR.schedule(() -> disableLatestComponents(runtime, message), timeout, TimeUnit.SECONDS);
    }

    public static void scheduleOriginal(BotRuntime runtime, InteractionHook hook) {
        int timeout = runtime.config().commands().componentTimeoutSeconds();
        if (timeout <= 0) {
            return;
        }
        hook.retrieveOriginal().queue(
                message -> schedule(runtime, message),
                error -> runtime.logEvent("Could not schedule component timeout: " + error.getMessage()));
    }

    private static void disableLatestComponents(BotRuntime runtime, Message message) {
        message.getChannel().retrieveMessageById(message.getId()).queue(latest -> {
            if (latest.getComponents().isEmpty()) {
                return;
            }
            List<MessageTopLevelComponent> disabled = latest.getComponents().stream()
                    .filter(component -> component.getType() == Component.Type.ACTION_ROW)
                    .map(component -> component.asActionRow().asDisabled())
                    .map(MessageTopLevelComponent.class::cast)
                    .toList();
            if (disabled.isEmpty()) {
                return;
            }
            latest.editMessageComponents(disabled).queue(
                    ignored -> { },
                    error -> runtime.logEvent("Could not disable expired controls: " + error.getMessage()));
        }, error -> runtime.logEvent("Could not refresh message before disabling controls: " + error.getMessage()));
    }
}
