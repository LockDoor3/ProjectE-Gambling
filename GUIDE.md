# ProjectE Gambling

A ProjectE add-on for Minecraft 1.20.1, Forge 47.4.28, Java 17, and ProjectE 1.0.1 (PE1.0.1). The interface supports English and Russian. Documentation and mod metadata use English.

## Installation

Use `build/libs/projecte_gambling-1.0.0.jar` alongside the ProjectE JAR in the `mods` folder. When upgrading, move the previous add-on JAR out of that folder before launching. Install the same Gambling version on the client and server. Open a Transmutation Table or Tablet and select **ProjectE Gambling**.

## Games

- **Crash.** The multiplier grows along a curve and doubles every 7.5 seconds until settlement or the cap. The right panel shows the wager, quick wager controls, and the potential payout. Recent rounds appear in a horizontal bar at the top of each game. Hover a result for details.
- **Roulette.** Bet on even, odd, zero, or one of three ranges: 1–12, 13–24, and 25–36. Each range covers 12 of 37 outcomes. Nine numbers are visible on the reel, and the landed number briefly grows after the spin. Payouts are rounded down to whole EMC.
- **Upgrader.** Enter a wager and target payout or use the 1.5×, 2×, 5×, or 10× target presets. The colored dial shows the chance and its rating. The win chance is RTP × wager ÷ target payout. The minimum is 1%, and the absolute maximum is 100× the wager.
- **Minesweeper.** Choose between 1 and 24 mines on a 5×5 board. Safe tiles animate when revealed. Hitting a mine reveals all mine positions. The center of the cash-out button shows the current multiplier. The game pays out automatically if every safe tile has been found or the next reveal would exceed the multiplier cap.

Gambling uses your ProjectE EMC balance and saves statistics and the latest 50 results. Closing Gambling keeps Crash and Minesweeper rounds active while the Transmutation screen remains open. Leaving Transmutation or disconnecting settles the active round as a loss. After an unplanned restart, the server refunds unsettled wagers that were saved in player data.

Statistics show total wagered, total paid out, net result, completed rounds, wins, and win rate. For saves from earlier versions, wager and payout totals are recovered from the retained history and marked if older rounds could not be included.

The compact history is game-specific. Select its history button to open the full list filtered to that game, or use History in the sidebar to see all rounds. A settled round is revealed locally once its animation ends. Upgrader records that predate chance tracking are available in the full list.

Statistics can be filtered by game. Per-game totals include all new rounds and any older rounds retained at the time of the upgrade. The interface marks partial totals when earlier round records were already unavailable.

Crash supports optional auto cashout at the chosen multiplier if it was reached before or at the crash point. In Minesweeper, Auto-open picks unopened tiles one at a time, only in the active round and after each server confirmation. The slow, normal, and fast intervals are 1,000, 750, and 500 ms. Stop or use the manual cash-out button to cancel future reveals.

Settings let you choose separate durations of 1.0–3.0 seconds for Roulette and Upgrader. Duration changes apply to the next animation. Minesweeper tiles animate for 500 ms without delaying tile selection.

Wager and target fields accept EMC shortcuts such as `1k`, `1kk`, `1m`, `1b`, and `1t`. Decimal quantities such as `1.5k` are accepted when they resolve to a whole number of EMC.

## Configuration

Forge creates `serverconfig/projecte_gambling-server.toml` in each world folder. Defaults are 95% RTP, wagers from 100 to 10,000,000 EMC, a 50× multiplier cap for Crash, Roulette and Minesweeper, and a one-second cooldown. The wager limits apply to the stake. Payouts scale with the stake and the game multiplier. Existing worlds keep their saved wager limits. Each game can be disabled. Animation, local result sounds, and result volume preferences are saved in `config/projecte_gambling-client.toml`.

Use `/projecte_gambling set maxlimit <amount>` or `/projecte_gambling set minlimit <amount>` to update and save the world's limits in-game. The commands require cheats in single-player or permission level 2 on a dedicated server.

## Building

Place `ProjectE-1.20.1-PE1.0.1.jar` in `libs` and run `gradlew.bat build`. Run `gradlew.bat casinoMathTest` to check RTP, rounding, large wagers, and the 1% Upgrader boundary.







