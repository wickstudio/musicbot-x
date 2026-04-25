package studio.wick.musicbotx;

import javax.swing.SwingUtilities;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import studio.wick.musicbotx.config.AppConfig;
import studio.wick.musicbotx.config.ConfigManager;
import studio.wick.musicbotx.dashboard.DashboardFrame;

public final class MusicBotX {
    private static final Logger log = LoggerFactory.getLogger(MusicBotX.class);

    private MusicBotX() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                log.error("Uncaught exception on thread {}", thread.getName(), error));
        try {
            AppConfig config = ConfigManager.load();
            BotRuntime runtime = new BotRuntime(config);

            if (config.dashboard().enabled() && !Boolean.getBoolean("nogui")) {
                SwingUtilities.invokeLater(() -> {
                    DashboardFrame dashboard = new DashboardFrame(runtime, config.dashboard());
                    runtime.attachDashboard(dashboard);
                    dashboard.open();
                });
            }

            Runtime.getRuntime().addShutdownHook(new Thread(runtime::shutdown, "musicbotx-shutdown"));
            runtime.start();
        } catch (Exception ex) {
            log.error("MusicBot X failed to start", ex);
            System.exit(1);
        }
    }
}
