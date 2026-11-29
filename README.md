<p align="center">
  <img src="src/main/resources/logo.png" alt="Project E Gambling Logo" width="160" height="160">
</p>

# ProjectE Gambling

## Overview

ProjectE Gambling adds four animated minigames to the ProjectE transmutation interface. It uses the player's existing, in-game EMC balance. The mod offers no real-money bets, purchases, or payouts.

## Features

- Server-authoritative wagers, outcomes, and payouts.
- Shared and per-game history and statistics with filters.
- Optional result sounds, adjustable Roulette and Upgrader animation speeds, and EMC input shortcuts.
- Crash auto cash-out and sequential opening of random closed Mines tiles.

## Minigames

### Crash

Cash out before the multiplier crashes. An optional target automatically cashes out if the server reaches it. Manual cash-out is available during a round.

### Roulette

Bet on even, odd, zero, or one of three dozen ranges. The reel stops at the server-selected number and shows the round's net result.

### Upgrader

Enter a wager and desired payout. The displayed chance depends on the wager, payout, and server RTP. Use the multiplier or probability presets to fill the payout field.

### Mines

Open safe tiles on a 5×5 board and cash out before hitting a mine. Choose 1–24 mines. Optional auto-open picks one unopened tile at a time and waits for confirmation. It stops on a mine, manual cash-out, or cancellation.

## Requirements

- Minecraft 1.20.1
- Forge 47.4.28 or later within Forge 47
- Java 17
- ProjectE 1.20.1 PE1.0.1, installed separately

## Installation

Place `projecte_gambling-1.0.0.jar` and ProjectE in `mods`. For multiplayer, install matching versions on the client and server. Open a Transmutation Table or Tablet and select **ProjectE Gambling**.

If upgrading from a development build, back up your world and move the older add-on JAR out of `mods`. On first load, the release migrates compatible legacy config values and each player's existing statistics and history to the new mod ID. The new config's nondefault values take precedence. Use the backup if you need to return to an older build.

## Configuration

Forge creates `<world>/serverconfig/projecte_gambling-server.toml` with game toggles, RTP, wager limits, a multiplier cap, and a cooldown. Default RTP is 95%. Default wagers range from 100 to 10,000,000 EMC. The client config at `config/projecte_gambling-client.toml` stores sound, animation, and Crash auto cash-out preferences.

## Commands and Permissions

- `/projecte_gambling set minlimit <amount>`
- `/projecte_gambling set maxlimit <amount>`

Commands require permission level 2 or higher and validate the relationship between the minimum and maximum limits. Values are saved to the server config.

## Supported Languages

English, Russian, German, French, Spanish, Brazilian Portuguese, Simplified Chinese, Traditional Chinese, Japanese, Korean, Polish, Ukrainian, Italian, Turkish, and Czech. The mod follows Minecraft's language selection. English is the fallback.

## Building from Source

Place `ProjectE-1.20.1-PE1.0.1.jar` in `libs/`. Build with `gradlew.bat build` on Windows or `./gradlew build` on Linux or macOS. The JAR is written to `build/libs/`. The `gamblingMathTest` task runs the deterministic gameplay and release regression checks.

## License

The mod's original source is licensed under [MIT](LICENSE). See [Third-party notices](THIRD-PARTY.md) for audio provenance and dependency information.

## Author

SSS_Loc

