# Sleepium Continued

A performance mod for Minecraft 1.20.1 Forge, Java 17, client and server. Made purely for modpack creators, to make the
server and client of large modpacks perform better. Built on [Sleepium](https://github.com/ha7gawa/sleepium) by
ha7gawa, with speed-ups combined from other open-source mods. I made it because keeping many performance mods updated and
not clashing was tiring. Made with heavy AI help. All sources, versions and licenses: [NOTICE.md](NOTICE.md).

The authors of those projects do not make or support it. Report problems [here](../../issues), not to them.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## You don't have to install these mods if you installed Sleepium Continued:

- Alternate Current
- BiomeSpy
- Clumps
- FastFurnace
- FastQuit
- FastWorkbench
- fism
- Ksyxis
- Optimized Fullbright (press G)
- Structure Layout Optimizer

Only partly inside (the original does more, and using both together was not tested):

- BadOptimizations
- Collections of Optimizations
- GeckoLib Animation Optimizer
- gbf (GeckoBetterFPS)
- ImmediatelyFast
- Lightspeed
- PackForge
- Particle Core
- Quick Pack

## What to install

- [Embium](https://github.com/Siirio/embium), required on the client: the chunk renderer and settings screen. With it
  you can skip a few more mods, see its list
- Do not install the original Sleepium or OptiFine beside it
- For shaders use Emberlens in place of Oculus. Both have the mod id `oculus`, so only one of them fits
- Work well beside it: ModernFix, FerriteCore, C2ME (c2meforge), Entity Culling

## Build

Embium is compiled against, so clone it beside this folder and build it first:

```
git clone https://github.com/Siirio/embium.git ../embium
cd ../embium
./gradlew build
cd -
./gradlew build
```

The jar is in `build/libs`. Some mods are compiled against and never shipped, so their jars are not in this repository.
Put in `libs/compat/`: MixinSquared 0.3.6-beta.1 and the mods that `src/main/java/dev/lull/merged/compat/mixin` hooks
into (one folder there per mod).

The release jar also carries three unchanged jars from `libs/bundled/`: mixinsquared-forge 0.3.6-beta.1, Radium 0.15.0 and
[Bons and Furious 1.1.4](https://github.com/BonsUnleashed/bons-and-furious/releases/tag/v1.1.4).

## License

GPL-3.0-only ([LICENSE](LICENSE), [COPYING](COPYING)). Code taken from other projects keeps its own notices, listed in
[NOTICE.md](NOTICE.md).
