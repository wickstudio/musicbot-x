# MusicBot X

<p align="center">
  <img src="https://i.imgur.com/54brwyM.png" alt="MusicBot X logo" width="520">
</p>

<p align="center">
  <a href="https://github.com/wickstudio/musicbot-x/actions/workflows/ci.yml"><img alt="CI" src="https://img.shields.io/github/actions/workflow/status/wickstudio/musicbot-x/ci.yml?branch=main&label=CI&style=for-the-badge"></a>
  <a href="https://github.com/wickstudio/musicbot-x/releases"><img alt="Release" src="https://img.shields.io/github/v/release/wickstudio/musicbot-x?include_prereleases&style=for-the-badge"></a>
  <a href="LICENSE"><img alt="License" src="https://img.shields.io/github/license/wickstudio/musicbot-x?style=for-the-badge"></a>
  <a href="https://github.com/wickstudio/musicbot-x/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/wickstudio/musicbot-x?style=for-the-badge"></a>
  <a href="https://github.com/wickstudio/musicbot-x/forks"><img alt="Forks" src="https://img.shields.io/github/forks/wickstudio/musicbot-x?style=for-the-badge"></a>
  <a href="https://discord.gg/wicks"><img alt="Support" src="https://img.shields.io/badge/Discord-Support-5865F2?logo=discord&logoColor=white&style=for-the-badge"></a>
</p>

MusicBot X is a modern Discord music bot by **Wick Studio**. It is built around JDA 6 slash commands, Lavaplayer playback, interactive Discord controls, JSON language packs, and a local Swing dashboard for operators.

Current release line: `v2`

## Highlights

- Slash and prefix command modes: choose `BOTH`, `SLASH`, or `PREFIX` in `config.txt`.
- Interactive controls: pause, resume, skip, stop, queue, and search result select menus.
- Multilingual bot responses: set `bot.language` to `en`, `ar`, `tr`, `es`, `ru`, `fr`, or `de`.
- Spotify URL resolving: Spotify links are converted into title/artist searches through enabled sources.
- Startup voice auto-join: optionally join a configured voice channel when the bot starts.
- Local dashboard: live stats, runtime logs, slash refresh, invite copy, config shortcut, stop playback, and shutdown.
- Per-guild settings: text channel lock, voice channel lock, DJ role, volume, and loop mode.
- Java 17 runtime with JDA 6.4.1, Lavaplayer 2.2.6, and Lavalink YouTube source 1.18.0.

## Supported Sources

MusicBot X supports YouTube, SoundCloud, Bandcamp, Vimeo, Twitch streams, sandboxed local files, and public HTTP URLs. Local files must be placed in the `media` folder beside `config.txt`; private and internal network targets are blocked.

Supported formats include MP3, FLAC, WAV, Matroska/WebM with AAC/Opus/Vorbis, MP4/M4A with AAC, OGG with Opus/Vorbis/FLAC, AAC streams, M3U, and PLS.

## Quick Start

Build the shaded jar on Windows:

```powershell
.\scripts\build.ps1
```

Build the shaded jar on Linux/macOS:

```sh
chmod +x scripts/build.sh
./scripts/build.sh
```

Run once to generate `config.txt` beside `musicbot-x.jar`:

```powershell
java -jar musicbot-x.jar
```

Edit `config.txt` using the full template in the [Configuration](#configuration) section, then start the bot:

```powershell
java -jar musicbot-x.jar
```

Linux:

```sh
chmod +x scripts/run.sh
./scripts/run.sh
```

Headless Linux servers:

```sh
JAVA_OPTS="-Dnogui=true" ./scripts/run.sh
```

Production environment variables:

```powershell
$env:MUSICBOTX_TOKEN="YOUR_BOT_TOKEN"
$env:MUSICBOTX_OWNER_ID="123456789012345678"
$env:MUSICBOTX_LANGUAGE="en"
java -Dnogui=true -jar musicbot-x.jar
```

## Commands

MusicBot X can run slash commands, prefix commands, or both. Prefix commands require the Message Content Intent in the Discord Developer Portal. Slash commands are registered automatically on startup when `commands.auto_register_slash_commands` is `true`.

Core commands:

- `/play query:<song|url|stream|file>` queues music and starts playback.
- `/search query:<text> source:<youtube|soundcloud>` opens a select menu of results.
- `/nowplaying` shows the current track with player buttons.
- `/queue` shows upcoming tracks.
- `/skip` skips the current track.

DJ/admin controls:

- `/pause`, `/resume`, `/stop`
- `/volume amount:<0-150>`
- `/filter preset:<off|bass_boost|equalizer|karaoke|nightcore>`
- `/loop mode:<off|track|queue>`
- `/shuffle`
- `/remove position:<number>`

Server setup:

- `/settings view`
- `/settings set-text channel:<channel>`
- `/settings clear-text`
- `/settings set-voice channel:<voice>`
- `/settings clear-voice`
- `/settings set-dj role:<role>`
- `/settings clear-dj`

See [docs/COMMANDS.md](docs/COMMANDS.md) for behavior details.

## Configuration

MusicBot X creates `config.txt` from [src/main/resources/config.example.txt](src/main/resources/config.example.txt). Keep real tokens in `config.txt` or environment variables, not in Git.

After the first run, edit the generated `config.txt`, not `config.example.txt`. The example file is only the template used when `config.txt` does not exist yet. Restart the bot after changing `bot.language`; slash command descriptions may also need a command refresh and can take time to update globally on Discord.

Full `config.txt` template:

```yaml
# MusicBot X config.txt
# Put this file in the same folder as musicbot-x.jar.
# Created by Wick Studio: https://github.com/wickstudio | https://discord.gg/wicks

discord:
  # Paste your Discord bot token here.
  token: "PUT_YOUR_BOT_TOKEN_HERE"

  # Replace 0 with your Discord user ID.
  owner_ids:
    - 0

  # Optional: add test server IDs here for instant slash-command updates.
  # Leave as [] for global commands.
  command_guild_ids: []

  # Bot status: ONLINE, IDLE, DO_NOT_DISTURB, INVISIBLE.
  # You can also use DND for DO_NOT_DISTURB.
  online_status: "ONLINE"

  # Activity types: PLAYING, LISTENING, WATCHING, STREAMING.
  activity:
    type: "LISTENING"
    text: "MusicBot X"

bot:
  brand_name: "MusicBot X"
  version: "v1"
  # Available: en, ar, tr, es, ru, fr, de
  language: "en"
  embed_color: "#14B8A6"
  support_server: "https://discord.gg/wicks"
  github: "https://github.com/wickstudio/musicbot-x"
  default_volume: 80
  max_track_seconds: 0
  max_playlist_tracks: 500
  stay_in_channel: false

commands:
  # BOTH = slash commands and prefix commands
  # SLASH = slash commands only
  # PREFIX = prefix commands only
  mode: "BOTH"
  prefix: "!"
  mention_prefix: true
  auto_register_slash_commands: true
  # Seconds before public buttons and select menus become disabled. Use 0 to disable timeout.
  component_timeout_seconds: 300
  aliases:
    play: [ "p" ]
    search: [ "find", "ytsearch" ]
    nowplaying: [ "np", "current" ]
    queue: [ "q", "list" ]
    skip: [ "s" ]
    pause: []
    resume: [ "unpause" ]
    stop: [ "leave", "disconnect" ]
    volume: [ "vol" ]
    loop: [ "repeat" ]
    shuffle: [ "mix" ]
    remove: [ "rm", "delete" ]
    settings: [ "config" ]
    help: [ "commands" ]

voice:
  auto_join:
    # If true, MusicBot X joins this voice channel on startup and keeps the connection open.
    enabled: false
    channel_id: 0
    stay_connected: true

dashboard:
  enabled: true
  title: "MusicBot X Dashboard"
  refresh_seconds: 2

storage:
  guild_settings: "data/guild-settings.yml"

audio:
  youtube_playlist_pages: 10
  search_results: 10
  local_files_enabled: true
  spotify:
    # Spotify URLs are resolved to a searchable title/artist and played from the enabled audio sources.
    enabled: true
    resolve_timeout_seconds: 5
  sources:
    youtube: true
    soundcloud: true
    bandcamp: true
    vimeo: true
    twitch: true
    http: true
```

Supported values are `en`, `ar`, `tr`, `es`, `ru`, `fr`, and `de`. Full names like `english`, `arabic`, and `turkish` also work.

Set `voice.auto_join.enabled: true` and `voice.auto_join.channel_id` to make the bot join a voice channel on startup.

See [docs/CONFIGURATION.md](docs/CONFIGURATION.md) for the complete reference.

## Architecture

MusicBot X is intentionally split into small runtime modules:

- `config`: YAML loading, defaults, and environment overrides.
- `i18n`: JSON language packs and fallback translation loading.
- `settings`: per-guild persisted settings.
- `audio`: Lavaplayer manager, guild schedulers, queue state, search, and source registration.
- `commands`: slash command registration and handlers.
- `discord`: component interactions, select menus, and Discord event routing.
- `dashboard`: local Swing dashboard for operators.

See [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for a deeper overview.

## Development

Run a local build before opening a pull request:

```sh
./scripts/build.sh
```

On Windows:

```powershell
.\scripts\build.ps1
```

GitHub Actions also builds the project on pushes and pull requests. Tagged releases like `v1` build and upload the shaded `musicbot-x.jar` as a workflow artifact.

## Publishing Notes

Before publishing, create a fresh GitHub repository under `wickstudio`, review the package name, update invite links in `config.example.txt`, and add project screenshots or branding assets.

MusicBot X is not affiliated with Discord, JDA, Lavaplayer, Spotify, YouTube, or Lavalink. Respect the Terms of Service of Discord and every media platform you allow users to access.

## License

MusicBot X is released under the [MIT License](LICENSE).
