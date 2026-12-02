[← Project Gambling](../README.md) · [Русский](INSTALL.ru.md)

# Installation

## Downloads and requirements

| Component | Version |
| --- | --- |
| Minecraft Java Edition | **1.20.1** |
| Java | **17** |
| Forge | **47.4.28 or later in the 47.x series** · [Forge downloads][forge] |
| ProjectE | **PE1.0.1 for Minecraft 1.20.1** · [Download ProjectE][projecte] |
| Project Gambling | **1.0.2** · [Download from CurseForge][curseforge] |

Download the two mod JARs separately. For Minecraft 1.20.1, the Gambling file is `ProjectGambling-1.0.2-1.20.1.jar`. For Minecraft 1.21.1, use `ProjectGambling-1.0.0-1.21.1.jar` with Java 21, NeoForge 21.1.209 or newer in the 21.1 series, and ProjectE PE1.1.0.

## Singleplayer

1. Open or create a **Minecraft 1.20.1 Forge** profile in your launcher.
2. Open that profile's game folder and place both JARs in `mods/`.
3. Start the profile and load a world.
4. Open a **Transmutation Table** or **Transmutation Tablet**. Select **Gambling** in the transmutation window. The button follows your Minecraft language.

## Dedicated server

1. Stop the server and confirm that it runs **Minecraft 1.20.1**, a compatible **Forge 47.x** build, and **Java 17**.
2. Put both JARs in the server's `mods/` folder. Each player needs the same mod versions in their own profile's `mods/` folder.
3. Start the server and join. Open the Transmutation Table or Tablet, then select **Gambling**.

Forge creates a config for each world at `<world>/serverconfig/projecte_gambling-server.toml`. See the [game guide](../GUIDE.md#configuration) for settings and administrator commands.

## Upgrade from an older build

1. Stop Minecraft or the server and back up the world folder.
2. Move the older Gambling JAR out of `mods/`, then place the new JAR there. Update both sides in multiplayer.
3. Load the world. The mod migrates supported legacy settings, player history, and statistics. Values already customized in the new config take precedence.

To roll back, restore the world backup made before the upgrade.

## If the button is missing

- Check **Mods** in the Minecraft main menu. Both **ProjectE** and **Project Gambling** should be listed.
- Check that both JARs are in the active profile's `mods/` folder and that the profile uses the Forge version listed above.

[forge]: https://files.minecraftforge.net/net/minecraftforge/forge/index_1.20.1.html
[projecte]: https://www.curseforge.com/minecraft/mc-mods/projecte/files/4901949
[curseforge]: https://www.curseforge.com/minecraft/mc-mods/projecte-gambling
