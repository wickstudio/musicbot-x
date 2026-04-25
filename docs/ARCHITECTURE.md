# Architecture

MusicBot X is a clean Java 17 project. The goal is to keep Discord code, audio code, configuration, and the local dashboard separated enough that each part can evolve without dragging the rest of the codebase with it.

## Runtime Flow

1. `MusicBotX` loads `config.txt`.
2. `BotRuntime` creates shared services.
3. `MusicService` registers Lavaplayer sources.
4. JDA starts and attaches `DiscordEventListener`.
5. `CommandRegistry` upserts slash commands.
6. Optional voice auto-join connects to `voice.auto_join.channel_id`.
7. Commands call `MusicService` and update Discord with embeds/components.

## Audio Model

`MusicService` owns one `DefaultAudioPlayerManager` and one `GuildMusicManager` per guild.

Each guild manager contains:

- `AudioPlayer`
- `TrackScheduler`
- `AudioPlayerSendHandler`

The scheduler owns the queue and loop behavior. Queue snapshots are immutable records used by commands and the dashboard.

Spotify URLs are resolved before Lavaplayer loading. The resolver reads public Spotify metadata, converts it into a title/artist search query, then queues the best playable match from the enabled audio sources.

## Discord Model

Slash commands are implemented as classes under `studio.wick.musicbotx.commands`.

Buttons and select menus are handled by `ComponentController`. Search result menus are backed by `SearchSessionStore` and expire automatically. Public components are disabled after the configured timeout so stale controls cannot stay active forever.

## Storage Model

The main configuration stays in `config.txt` beside `musicbot-x.jar`. Guild-level state is stored in `data/guild-settings.yml` so server admins can change settings from Discord without rewriting the main config.

## Dashboard Model

The dashboard is local-only Swing UI. It does not expose an HTTP port and does not require a browser. It reads runtime stats from `BotRuntime` and shows a rolling event log.
