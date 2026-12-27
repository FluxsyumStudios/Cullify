<p align="center"><img src="docs/logo/banner-wide.svg" width="100%" alt="Cullify: plant level of detail"></p>

<p align="center">Level of detail for grass, flowers and other plants.</p>

Plants are among the most expensive things Minecraft draws: a single tuft of grass has as many faces as two thirds of a full block, and a plains biome has thousands of them. Cullify draws distant plants with simpler models, so the field still looks like a field.

| Distance (Balanced) | What is drawn |
| --- | --- |
| 0 to 48 blocks | The original model |
| 48 to 168 | Eight small steps. Each plant slowly closes one of its two planes, and some sink into the ground while the others get a little wider |
| Beyond 168 | 30% of the plants, one plane each: about 15% of the original faces |

Every plant changes at its own moment, so there is no visible border. Whatever is behind you changes first, before you look back.

Plants are not hidden by default. If you want that, set **Hide after** in the settings.

## Versions

| Minecraft | Fabric | NeoForge | Forge |
| --- | :---: | :---: | :---: |
| 26.4.1 | ✔ | ✔ | ✔ |
| 26.1.2 | ✔ | ✔ | |
| 1.21.1 | ✔ | ✔ | |
| 1.20.1 | ✔ | | ✔ |

Client side only: it works on any server. Fabric needs Fabric API. Sodium and Embeddium are supported and optional.

## Settings

Press `K`, type `/cullify`, or open it from Mod Menu, the mods list, or Sodium's video settings. Drag the light on the field to choose how far plants keep full detail. The mouse wheel and arrow keys fine-tune a value, and right-click restores its default.

`/cullify benchmark` turns the camera once with Cullify off and once with it on, then prints both results in chat. Turn VSync and the frame limit off first.

`config/cullify.json` has two more options:

- `rebuildsPerTick`: how many chunk sections may be rebuilt per tick while you move (default 3).
- `excluded`: block ids that always keep their original model, such as `"minecraft:sugar_cane"`.

## Questions

**Does it work with plants from other mods?** Yes, when they use the usual crossed-planes model. Cullify looks at the shape of the model, not at a list of names.

**Bamboo? Leaves?** No. They are not crossed planes. Use a leaf culling mod next to Cullify.

**Are crops thinned out?** No. Crops, saplings, mushrooms, sugar cane and kelp get the simpler model far away, but every one of them stays visible.

## Building

You need JDK 25 to start Gradle. It downloads the JDKs each version needs.

```sh
./gradlew build                          # every version, jars in build/libs
./gradlew build -Ponly=1.21.1-neoforge   # just one
```

| Folder | Contents |
| --- | --- |
| `common` | Everything that does not touch Minecraft: levels, scheduling, settings, screen |
| `mc` | Code shared by Minecraft versions with the same API |
| `loader` | Code shared by versions of the same loader |
| `versions` | One folder per jar: dependency versions and the few files only it needs |
| `gradle` | One build script per loader |

## License

[GPL-3.0](LICENSE)
