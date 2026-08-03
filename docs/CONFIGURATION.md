# Configuration

MusicBot X uses a primary YAML config file and a separate guild settings file.

## File Locations

- `config.txt`: put this file beside `musicbot-x.jar`; created automatically on first boot.
- `data/guild-settings.yml`: created when guild settings are changed.
- `src/main/resources/config.example.txt`: bundled default template.

After the first boot, edit the generated `config.txt`. Editing `src/main/resources/config.example.txt` only changes the template for future generated configs or future builds.

You can override the config path:

```powershell
java -Dmusicbotx.config=C:\bots\musicbotx\config.txt -jar musicbot-x.jar
```

## Environment Overrides

These are recommended for production:

```powershell
$env:MUSICBOTX_TOKEN="YOUR_BOT_TOKEN"
$env:MUSICBOTX_OWNER_ID="123456789012345678"
```

Environment values override the matching YAML values at runtime.

`MUSICBOTX_LANGUAGE` can also override `bot.language` when you want to switch language without editing the file.

## Important Fields

`discord.token`

The Discord bot token. Keep this private and never commit it.

`discord.owner_ids`

Users with top-level bot ownership permissions.

`discord.command_guild_ids`

Optional guild IDs for instant slash command updates during development. Leave empty for global commands.

`discord.online_status`

Bot presence status. Supported values are `ONLINE`, `IDLE`, `DO_NOT_DISTURB`, `DND`, and `INVISIBLE`.

`discord.activity`

Bot activity shown in Discord. Supported activity types are `PLAYING`, `LISTENING`, `WATCHING`, and `STREAMING`.

`commands.mode`

Controls how users can run commands:

- `BOTH`: slash commands and prefix commands.
- `SLASH`: slash commands only.
- `PREFIX`: prefix commands only.

`commands.prefix`

Prefix for normal message commands, for example `!play` or `!p`.

`commands.mention_prefix`

Allows commands to be triggered by mentioning the bot, for example `@MusicBot X play never gonna give you up`.

`commands.auto_register_slash_commands`

Registers slash commands automatically when the bot starts. The dashboard can also refresh slash commands manually.

`commands.component_timeout_seconds`

Seconds before public buttons and select menus are disabled. Use `0` to keep components active.

`commands.aliases`

Per-command aliases for prefix commands. Example:

```yaml
commands:
  aliases:
    play: [ "p" ]
    queue: [ "q", "list" ]
    nowplaying: [ "np" ]
```

Prefix commands require the Message Content Intent to be enabled in the Discord Developer Portal.

`voice.auto_join.enabled`

If `true`, the bot joins one configured voice channel after startup.

`voice.auto_join.channel_id`

Voice channel ID used by startup auto-join. Set this when `voice.auto_join.enabled` is `true`.

`voice.auto_join.stay_connected`

Documents the intended hosting behavior for the auto-join channel. MusicBot X keeps the connection open until shutdown.

`bot.default_volume`

Default volume for new guild players. Range: `0` to `150`.

`bot.language`

Language used for Discord responses, buttons, menus, and slash command descriptions. Supported short codes are `en`, `ar`, `tr`, `es`, `ru`, `fr`, and `de`. Full names like `english`, `arabic`, and `turkish` also work as aliases.

Restart the bot after changing this value. Existing Discord messages keep their old button labels, and global slash command descriptions can take time to update unless commands are registered to a test guild.

`bot.max_track_seconds`

Maximum track length. Set `0` for no limit.

`bot.max_playlist_tracks`

Maximum playlist entries queued from one load action.

`dashboard.enabled`

Enables the simple local Swing dashboard. It includes live stats, runtime logs, slash command refresh, invite copying, a config shortcut, stop playback, and shutdown. Use `-Dnogui=true` on servers.

`audio.local_files_enabled`

Allows `/play` to load local files from the `media` folder beside `config.txt`. Absolute or relative paths outside that folder, traversal paths, symlink escapes, and network shares are rejected.

Raw HTTP playback accepts only publicly routable HTTP/HTTPS destinations. Private, loopback, link-local, multicast, documentation, benchmark, and internal redirect/DNS targets are rejected.

`audio.spotify.enabled`

Allows Spotify URLs to be resolved into searchable title/artist text. Spotify audio is not streamed directly; the bot resolves the Spotify metadata and queues the best match from the enabled audio sources.

`audio.spotify.resolve_timeout_seconds`

Network timeout for Spotify URL metadata resolving.

## Per-Guild Settings

Guild settings are changed through Discord:

```text
/settings set-text
/settings set-voice
/settings set-dj
/volume
/loop
```

Those values are persisted in `data/guild-settings.yml`.
