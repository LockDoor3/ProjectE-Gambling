<p align="center">
  <img src="src/main/resources/logo.png" alt="Project Gambling logo" width="160" height="160">
</p>

<p align="center"><strong>English</strong> · <a href="README.ru.md">Русский</a></p>

<h1 align="center">Project Gambling</h1>

<p align="center">Four animated EMC minigames in your ProjectE Transmutation Table or Tablet.</p>

<p align="center">
  <a href="https://www.curseforge.com/minecraft/mc-mods/projecte-gambling"><img src="https://img.shields.io/badge/CurseForge-Download-F16436?style=for-the-badge&amp;logo=curseforge&amp;logoColor=white" alt="Download on CurseForge"></a>
  <a href="https://github.com/LockDoor3/ProjectE-Gambling"><img src="https://img.shields.io/badge/GitHub-Source-24292F?style=for-the-badge&amp;logo=github" alt="Source on GitHub"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Minecraft-1.20.1-4D7C36?style=flat-square" alt="Minecraft 1.20.1">
  <img src="https://img.shields.io/badge/Forge-47.4.28%2B-E09542?style=flat-square" alt="Forge 47.4.28 or later in the 47.x series">
  <img src="https://img.shields.io/badge/Java-17-C55530?style=flat-square" alt="Java 17">
  <img src="https://img.shields.io/badge/Forge_release-1.0.2-8652C7?style=flat-square" alt="Forge release 1.0.2">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-MIT-238357?style=flat-square" alt="MIT License"></a>
</p>

## Quick start

1. Download [Project Gambling on CurseForge][curseforge] and [ProjectE PE1.0.1][projecte].
2. Install both JARs in the `mods/` folder of a **Minecraft 1.20.1** profile running **Java 17** and **Forge 47.4.28 or newer in the 47.x series**.
3. Open a **Transmutation Table** or **Transmutation Tablet** and select **Gambling**.

See the [installation guide](docs/INSTALL.md) for singleplayer, dedicated servers, and upgrades from older builds.

> All wagers and payouts use in-game EMC only.

## Four ways to play

| Game | How it works |
| --- | --- |
| **Crash** | Watch the multiplier climb and cash out before the crash. Set an optional auto cash-out target. |
| **Roulette** | Bet on even, odd, zero, or one of the three dozens. The reel lands on the confirmed number and shows your net result. |
| **Upgrader** | Set a target payout and see your chance of success before betting. Use a probability or multiplier preset to fill the target. |
| **Mines** | Set 1–24 mines on a 5×5 board. Open safe tiles to raise the multiplier, then cash out. Auto-open can pick one tile at a time. |

## History, settings, and languages

- **History and statistics** — review the last 50 rounds and filter by game. Statistics include total wagered, total paid out, net result, and win rate.
- **EMC shortcuts** — enter a wager as `1k`, `1kk` or `1m`, `1b`, or `1t`. Decimal shortcuts such as `1.5k` work when they resolve to whole EMC.
- **Interface settings** — adjust Roulette and Upgrader spin durations and result sound volume. Choose the interface language in Minecraft.

The interface is available in English, Russian, German, French, Spanish, Brazilian Portuguese, Simplified and Traditional Chinese, Japanese, Korean, Polish, Ukrainian, Italian, Turkish, and Czech.

## Documentation

| Document | What you'll find |
| --- | --- |
| [Installation](docs/INSTALL.md) | Downloads, version requirements, client and server setup, and upgrades |
| [Game guide](GUIDE.md) | Game rules, controls, EMC shortcuts, and server configuration |
| [Changelog](CHANGELOG.md) | Changes in the Forge and NeoForge releases |
| [Third-party notices](THIRD-PARTY.md) | Information about audio assets and dependencies |

### For developers

Put `ProjectE-1.20.1-PE1.0.1.jar` in `libs/`. Run `gradlew.bat build` on Windows or `./gradlew build` on Linux or macOS. The JAR is written to `build/libs/`. Run `gamblingMathTest` for gameplay regression checks or `checkLocales` to verify translation keys.

The source code is licensed under the [MIT License](LICENSE). Maintained by **SSS_Loc**. Project Gambling is an independent, unofficial add-on for ProjectE and is unaffiliated with the ProjectE developers.

[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949

