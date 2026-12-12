# Sleepium Continued and Embium (unofficial)

Two performance mods for Minecraft 1.20.1 Forge, Java 17, published by Siirio. I made them because keeping many
performance mods updated and not clashing was tiring. Made with heavy AI help.

| Mod | Folder | Mod id | Based on | Needs the other one |
|---|---|---|---|---|
| Sleepium Continued | the root | `sleepiumcontinued` | [Sleepium](https://github.com/ha7gawa/sleepium) by ha7gawa | No. The parts that work with Embium stay off without it |
| Embium, a chunk renderer | [`embium/`](embium) | `embeddium` | [Emberbium](https://github.com/shuttheirprayer/Emberbium) by Misanthropy | No |

Both are built on the work of those authors, with speed-ups combined from other open-source mods. All sources,
versions and licenses: [NOTICE.md](NOTICE.md).

The authors of those projects do not make or support these mods. Report problems [here](../../issues), not to them.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## What to install

- Do not install beside Embium: Embeddium, Rubidium or Emberbium (Embium takes their place)
- Do not install beside Sleepium Continued: the original Sleepium
- Do not install: OptiFine
- For shaders use Emberlens in place of Oculus. Both have the mod id `oculus`, so only one of them fits
- Work well beside them: ModernFix, FerriteCore, C2ME (c2meforge), Entity Culling

## Build

```
cd embium
./gradlew build
cd ..
./gradlew build
```

The jars are in `embium/build/libs` and `build/libs`. Some mods are compiled against and never shipped, so their jars
are not in this repository:

- `embium/libs/`: Entity Model Features, Entity Texture Features, Entity Culling, Blueprint, Vanilla Backport, Fancy
  World Animations and Emberlens
- `libs/compat/`: MixinSquared 0.3.6-beta.1 and the mods that `src/main/java/dev/lull/merged/compat/mixin` hooks into
  (one folder there per mod)

## License

Each mod keeps the license of the work it is based on: Sleepium Continued is LGPL-3.0-only ([LICENSE](LICENSE),
[COPYING](COPYING)), Embium is LGPL-3.0 ([embium/COPYING](embium/COPYING),
[embium/COPYING.LESSER](embium/COPYING.LESSER)). Code taken from other projects keeps its own notices, listed in
[NOTICE.md](NOTICE.md).
