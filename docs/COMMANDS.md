# Command Reference

MusicBot X uses slash commands, optional prefix commands, and Discord components. Most responses use embeds and player controls.

## Command Modes

Set the command system in `config.txt`:

```yaml
commands:
  mode: "BOTH"
  prefix: "!"
  auto_register_slash_commands: true
  aliases:
    play: [ "p" ]
    queue: [ "q" ]
    nowplaying: [ "np" ]
```

`BOTH` enables slash and prefix commands, `SLASH` enables only slash commands, and `PREFIX` enables only normal prefix commands. Slash commands auto-register on startup when `auto_register_slash_commands` is `true`.

Public buttons and select menus are disabled after `commands.component_timeout_seconds`.

Prefix commands use the same behavior as slash commands. Examples:

```text
!play lofi radio
!p https://example.com/song.mp3
!search synthwave mix
!q
!np
```

Prefix commands require the Message Content Intent in the Discord Developer Portal.

Spotify URLs are accepted by `/play` and prefix play commands when `audio.spotify.enabled` is `true`. The bot resolves the Spotify title/artist and queues the best playable match from the enabled audio sources.

## Music

`/play query:<song|url|stream|file>`

Loads a track, playlist, stream, public HTTP URL, or sandboxed local file. Plain text queries use YouTube search by default. Local files must be inside the `media` folder beside `config.txt`; private/internal network URLs and files outside that folder are rejected.

`/search query:<text> source:<youtube|soundcloud>`

Shows a select menu with search results. Only the user who started the search can use the menu.

`/nowplaying`

Shows the active track and player controls.

`/queue`

Shows the active queue. The first ten upcoming tracks are shown.

`/skip`

Skips the active track. The user must be in the active voice channel.

## DJ Controls

These require owner, Manage Server, or the configured DJ role:

```text
/pause
/resume
/stop
/volume amount:<0-150>
/filter preset:<off|bass_boost|equalizer|karaoke|nightcore>
/loop mode:<off|track|queue>
/shuffle
/remove position:<number>
```

`/stop` and prefix stop commands clear playback but keep the bot connected to the voice channel.

`/filter` without a preset shows the current filter. Filter presets persist per server and can also be changed with prefix commands such as `!filter bass_boost` and `!filter off`.

## Server Setup

These require owner or Manage Server:

```text
/settings view
/settings set-text channel:<text>
/settings clear-text
/settings set-voice channel:<voice>
/settings clear-voice
/settings set-dj role:<role>
/settings clear-dj
```

Text channel lock controls where commands can be used. Voice channel lock controls where playback can be started.

## Component Controls

Player buttons are shown on `/nowplaying` and successful `/play` responses.

- `Pause` and `Resume` require DJ permission.
- `Skip` requires voice-channel presence.
- `Queue` opens an ephemeral queue view.
- `Stop` requires DJ permission, clears playback, and keeps the bot in voice.
