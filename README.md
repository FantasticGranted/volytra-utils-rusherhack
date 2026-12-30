# Volytra Utils for RusherHack

RusherHack plugin port of [Volytra Utils](https://github.com/FantasticGranted/Volytra-Utils) 1.0.0, a Meteor Client addon for **Minecraft 1.21.11** with three combat/movement modules that use **VolytraFly-style acceleration flight**.

This is a **core plugin** (it uses mixins). It has no Meteor Client or VolytraFly dependency, and it uses its own plugin name, package (`com.volytrautils.rusher`) and module names, so it can be installed next to the VolytraFly RusherHack plugin.

## Modules (category: **Volytra Utils**)

| Module (in-game name) | Description |
|---|---|
| **volytra-utils-mace-smash** | Mace smash aura while hovering on an elytra. |
| **volytra-utils-lance** | Spear strikes from above on a ten tick beat, with perch follow, webs and crystal safety. |
| **volytra-utils-elytra-follow** | Follow a player in formation on the elytra. |

All settings from the Meteor version are kept (62 Mace Smash, 31 Lance, 12 Elytra Motion base + 10 Elytra Follow). Meteor setting groups appear as collapsible parent settings.

## Versions

- Minecraft **1.21.11** (the RusherHack API publishes `1.21.11-SNAPSHOT`)
- RusherHack 2.0 with plugins enabled (plugins are a developer-mode feature)
- Java 21
- Built on [RusherDevelopment/example-plugin](https://github.com/RusherDevelopment/example-plugin) and the core-plugin mixin setup from [RusherDevelopment/example-core-plugin](https://github.com/RusherDevelopment/example-core-plugin)

## Install

From the official [RusherHack plugins README, Installation](https://github.com/RusherDevelopment/rusherhack-plugins?tab=readme-ov-file#installation) (the example plugin README links to the same page):

1. Add the JVM flag `-Drusherhack.enablePlugins=true` to your Minecraft JVM arguments.
2. Create the folder `.minecraft/rusherhack/plugins/` in your Minecraft folder.
3. Download `volytra-utils-rusherhack-1.0.0.jar` from the [v1.0.0 release](https://github.com/FantasticGranted/volytra-utils-rusherhack/releases/tag/v1.0.0).
4. Put the jar in `.minecraft/rusherhack/plugins/` **before launching the game**. Core plugins use mixins and cannot be loaded or reloaded with `*reload`.
5. Start the game. The modules are in the **Volytra Utils** category.

## Build

```bash
./gradlew updateAccessWidener build
```

The jar is written to `build/libs/`.

Differential tests of the pure math helpers against the original sources (put a copy of Volytra-Utils at `/workspace/volytra-utils` or adjust paths in the script):

```bash
# see tests/DiffTest.java
```

## Port notes / differences from the Meteor version

- Meteor events (tick, player move, movement packet send pre/post, packet send/sent/receive, game left, position corrections) are reproduced with mixins at the same points Meteor uses, including GameLeft on world change and reconfiguration.
- Meteor rotations are reproduced locally (rotation applied around the movement packet, held for 4 ticks).
- Meteor friends checks use RusherHack's relation manager (friends).
- Meteor's packet tag mixin is replaced by a local weak identity map (`PacketTags`).
- **Lance fork detection:** the Meteor version checked whether a quiettee ElytraFly fork with a `serverSync` field was present. That ElytraFly does not exist on RusherHack, so Lance always uses the stock behaviour and re-opens the elytra itself.
- **Mace Smash NoFall warning:** checks RusherHack's module named `NoFall` instead of Meteor's NoFall class.
- Meteor fake players are not considered in explosion damage (RusherHack has no Meteor fake players).
- Not tested in-game.

## Credits

- **Volytra Utils** by [FantasticGranted](https://github.com/FantasticGranted/Volytra-Utils)
- **quiettee-utils** by Quiettee / [FragmentZero6b6t](https://github.com/FragmentZero6b6t/quiettee-utils) (GPL-3.0): Mace Smash, Lance, Elytra Follow implementations
- **VolytraFly** by [Volizray](https://github.com/Volizray/VolytraFly-Addon) (CC0-1.0): acceleration flight physics
- [vortex-addon](https://github.com/FantasticGranted/vortex-addon): prior attempt (no license file)
- **Meteor Client** by [Meteor Development](https://github.com/MeteorDevelopment/meteor-client) (GPL-3.0): the rotation, inventory, block, target and damage helper behaviour reimplemented in `compat/`
- RusherHack plugin template by Rusher Development LLC

## License

GPL-3.0. See [LICENSE](LICENSE) and [NOTICE](NOTICE). The upstream quiettee-utils code is GPL-3.0, so this port is distributed under GPL-3.0 even though Volytra-Utils itself carries an MIT license.
