# Tinkers' Construct (Fabric Port)

Unofficial port of [Tinkers' Construct](https://modrinth.com/mod/tinkers-construct) to **Fabric for Minecraft 26.3**.
Build modular tools from parts and materials, upgrade them with modifiers, and melt and cast metals in the smeltery.

This project is not affiliated with or endorsed by SlimeKnights. Please do not report its bugs to the original mod.

## Download

Download the latest `.jar` from the [Releases](https://github.com/VerdammtDave/tconstruct-fabric/releases) page and put it into your `mods` folder together with Fabric API. You do **not** need to build the mod yourself, the instructions under "Building" are only for developers.

## What is included

- Modular tools, Part Builder, Tinker Station, Crafting Station and modifiers
- Smeltery (Melter, Smeltery, Foundry), casting tables and basins, molten metals, tanks and fluid abilities on tools
- Slime islands, slime trees, sky slimes, cobalt ore, slime armor and gadgets
- In-game guide books, advancements, loot modifiers
- Optional JEI, Jade and Crafting Tweaks plugins

Tool leveling is a separate mod (Tinkers' Tool Leveling).

Not ported: Apotheosis and JSON Things support (no Fabric versions exist). Some Tinker armor trim textures are placeholders.

## Requirements

- Minecraft 26.3
- Fabric Loader 0.19.5 or newer
- Fabric API
- Java 25

The mod must be installed on the client and on the server.

## Building

```
./gradlew build
```

The jar ends up in `build/libs/`. The optional integrations are compiled against jars that are not part of this repository.
Put them into a `libs/` folder before building (download them from Modrinth):

- `Jade-mc26.3-Fabric-26.3.5.jar`
- `balm-fabric-26.3-26.3.0.3.jar`
- `craftingtweaks-fabric-26.3-26.3.0.2.jar`

JEI comes from a Maven repository and needs no manual step.

## Reporting bugs

Use the issue tracker of this repository. Include the Minecraft, Fabric Loader, Fabric API and mod version, and the `latest.log` or crash report.

## Credits and license

- [Tinkers' Construct](https://github.com/SlimeKnights/TinkersConstruct) and Mantle by SlimeKnights
- Tinker's Continuum / Continuum Construct (NeoForge port) by SlimeKnights and justduck25
- Fabric port by VerdammtDave

The code, textures and assets are licensed under the MIT License, see [LICENSE](LICENSE) and [NOTICE.md](NOTICE.md).

The Fabric port was developed with the help of AI (Claude).
