package studio.wick.musicbotx.dashboard;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import studio.wick.musicbotx.BotRuntime;
import studio.wick.musicbotx.RuntimeStats;
import studio.wick.musicbotx.config.AppConfig;

public final class DashboardFrame extends JFrame {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final String LOGO_URL = "https://i.imgur.com/54brwyM.png";
    private static final Color BACKGROUND = new Color(15, 23, 42);
    private static final Color PANEL = new Color(30, 41, 59);
    private static final Color PANEL_ALT = new Color(51, 65, 85);
    private static final Color TEXT = new Color(241, 245, 249);
    private static final Color MUTED = new Color(148, 163, 184);
    private static final Color ACCENT = new Color(20, 184, 166);
    private static final Color RED = new Color(185, 28, 28);

    private final BotRuntime runtime;
    private final Timer refreshTimer;
    private final JTextArea logs = new JTextArea();
    private final JLabel status = value("Starting");
    private final JLabel connectedAs = value("Connecting");
    private final JLabel uptime = value("0m 00s");
    private final JLabel guilds = value("0");
    private final JLabel activePlayers = value("0");
    private final JLabel queuedTracks = value("0");
    private final JLabel cachedSettings = value("0");
    private final JLabel commandMode = value("BOTH");
    private final JLabel prefix = value("!");
    private final JLabel configPath = value("config.txt");

    public DashboardFrame(BotRuntime runtime, AppConfig.Dashboard config) {
        super(config.title());
        this.runtime = runtime;

        ImageIcon icon = loadLogoIcon(180, 48);
        if (icon != null) {
            setIconImage(icon.getImage());
        }

        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(760, 560));
        setSize(860, 640);
        setLocationRelativeTo(null);
        setContentPane(content());
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                shutdownAndExit();
            }
        });

        int delay = Math.max(1, config.refreshSeconds()) * 1000;
        refreshTimer = new Timer(delay, ignored -> refresh());
        refreshTimer.start();
    }

    public void open() {
        setVisible(true);
        refresh();
    }

    public void appendLog(String line) {
        SwingUtilities.invokeLater(() -> {
            logs.append("[%s] %s%n".formatted(LocalTime.now().format(TIME), line));
            logs.setCaretPosition(logs.getDocument().getLength());
        });
    }

    private JPanel content() {
        JPanel root = panel(new BorderLayout(14, 14), BACKGROUND);
        root.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        root.add(header(), BorderLayout.NORTH);
        root.add(center(), BorderLayout.CENTER);
        root.add(actions(), BorderLayout.SOUTH);
        return root;
    }

    private JPanel header() {
        JPanel header = panel(new BorderLayout(14, 0), PANEL);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_ALT),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)));

        JLabel logo = new JLabel();
        ImageIcon icon = loadLogoIcon(360, 92);
        if (icon == null) {
            logo.setText("MusicBot X");
            logo.setForeground(TEXT);
        } else {
            logo.setIcon(icon);
        }

        JPanel right = transparent();
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(row("Status", status));
        right.add(row("Connected as", connectedAs));
        right.add(row("Uptime", uptime));

        header.add(logo, BorderLayout.WEST);
        header.add(Box.createHorizontalGlue(), BorderLayout.CENTER);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JPanel center() {
        JPanel center = transparent(new BorderLayout(14, 14));
        center.add(stats(), BorderLayout.NORTH);
        center.add(logs(), BorderLayout.CENTER);
        center.add(config(), BorderLayout.SOUTH);
        return center;
    }

    private JPanel stats() {
        JPanel grid = transparent(new GridLayout(2, 3, 10, 10));
        grid.add(card("Guilds", guilds));
        grid.add(card("Players", activePlayers));
        grid.add(card("Queued", queuedTracks));
        grid.add(card("Mode", commandMode));
        grid.add(card("Prefix", prefix));
        grid.add(card("Settings", cachedSettings));
        return grid;
    }

    private JPanel logs() {
        JPanel panel = panel(new BorderLayout(8, 8), PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_ALT),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));

        logs.setEditable(false);
        logs.setLineWrap(true);
        logs.setWrapStyleWord(true);
        logs.setForeground(TEXT);
        logs.setBackground(new Color(2, 6, 23));
        logs.setCaretColor(ACCENT);
        logs.setFont(new Font("Consolas", Font.PLAIN, 12));
        logs.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JScrollPane scroll = new JScrollPane(logs);
        scroll.setBorder(BorderFactory.createLineBorder(PANEL_ALT));
        panel.add(label("Runtime Log"), BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    private JPanel config() {
        JPanel panel = panel(new BorderLayout(10, 0), PANEL);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_ALT),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        panel.add(muted("Config file"), BorderLayout.WEST);
        configPath.setHorizontalAlignment(SwingConstants.RIGHT);
        panel.add(configPath, BorderLayout.CENTER);
        return panel;
    }

    private JPanel actions() {
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT, 8, 0), BACKGROUND);
        actions.add(button("Refresh Slash", ACCENT, runtime::refreshSlashCommands));
        actions.add(button("Copy Invite", PANEL_ALT, this::copyInvite));
        actions.add(button("Open Config", PANEL_ALT, () -> openPath(runtime.config().configPath())));
        actions.add(button("Stop Playback", RED, runtime::stopAllPlayback));
        actions.add(button("Shutdown", RED.darker(), this::shutdownAndExit));
        return actions;
    }

    private void refresh() {
        RuntimeStats stats = runtime.stats();
        status.setText(stats.status());
        connectedAs.setText(stats.connectedAs());
        uptime.setText(stats.uptime());
        guilds.setText(String.valueOf(stats.guilds()));
        activePlayers.setText(String.valueOf(stats.activePlayers()));
        queuedTracks.setText(String.valueOf(stats.queuedTracks()));
        cachedSettings.setText(String.valueOf(stats.cachedSettings()));
        commandMode.setText(stats.commandMode());
        prefix.setText(stats.prefix());
        configPath.setText(runtime.config().configPath().toString());
    }

    private void copyInvite() {
        JDA localJda = runtime.jda();
        if (localJda == null) {
            appendLog("Invite link is not available until JDA is connected.");
            return;
        }
        String invite = localJda.getInviteUrl(Permission.ADMINISTRATOR);
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(invite), null);
        appendLog("Invite link copied to clipboard.");
    }

    private void openPath(Path path) {
        if (!Desktop.isDesktopSupported()) {
            appendLog("Desktop integration is not available: " + path);
            return;
        }
        try {
            Desktop.getDesktop().open(path.toFile());
            appendLog("Opened " + path);
        } catch (IOException ex) {
            appendLog("Could not open " + path + ": " + ex.getMessage());
        }
    }

    private void shutdownAndExit() {
        refreshTimer.stop();
        runtime.shutdown();
        dispose();
        System.exit(0);
    }

    private static JPanel card(String name, JLabel metric) {
        JPanel card = panel(new BorderLayout(6, 6), PANEL);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PANEL_ALT),
                BorderFactory.createEmptyBorder(10, 12, 10, 12)));
        card.add(muted(name), BorderLayout.NORTH);
        metric.setFont(new Font("Segoe UI", Font.BOLD, 17));
        card.add(metric, BorderLayout.CENTER);
        return card;
    }

    private static JPanel row(String name, JLabel value) {
        JPanel row = transparent(new BorderLayout(8, 0));
        row.setMaximumSize(new Dimension(260, 24));
        row.add(muted(name), BorderLayout.WEST);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        row.add(value, BorderLayout.CENTER);
        return row;
    }

    private static JButton button(String text, Color background, Runnable task) {
        JButton button = new JButton(text);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setForeground(TEXT);
        button.setBackground(background);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(brighter(background)),
                BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        button.setFont(new Font("Segoe UI", Font.BOLD, 12));
        button.setMargin(new Insets(0, 0, 0, 0));
        button.addActionListener(ignored -> task.run());
        return button;
    }

    private static JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.BOLD, 16));
        return label;
    }

    private static JLabel value(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(TEXT);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        return label;
    }

    private static JLabel muted(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        return label;
    }

    private static JPanel panel(java.awt.LayoutManager layout, Color color) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(true);
        panel.setBackground(color);
        return panel;
    }

    private static JPanel transparent() {
        return transparent(new FlowLayout(FlowLayout.LEFT, 0, 0));
    }

    private static JPanel transparent(java.awt.LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static Color brighter(Color color) {
        return new Color(
                Math.min(255, color.getRed() + 28),
                Math.min(255, color.getGreen() + 28),
                Math.min(255, color.getBlue() + 28));
    }

    private static ImageIcon loadLogoIcon(int width, int height) {
        try {
            BufferedImage image = ImageIO.read(URI.create(LOGO_URL).toURL());
            if (image == null) {
                return null;
            }
            double scale = Math.min(width / (double) image.getWidth(), height / (double) image.getHeight());
            int scaledWidth = Math.max(1, (int) Math.round(image.getWidth() * scale));
            int scaledHeight = Math.max(1, (int) Math.round(image.getHeight() * scale));
            Image scaled = image.getScaledInstance(scaledWidth, scaledHeight, Image.SCALE_SMOOTH);
            return new ImageIcon(scaled);
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }
}
