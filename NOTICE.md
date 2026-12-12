# Notice

This repository holds two unofficial mods for Minecraft 1.20.1 Forge, published by Siirio. The authors of the work
they are based on do not make or support them. Both were changed with heavy AI help.

- **Sleepium Continued** (mod id `sleepiumcontinued`), a modified version of Sleepium
- **Embium** (mod id `embeddium`, folder `embium/`), a modified version of Emberbium

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## Original work

| Project | Copyright and author | Base | License | Where the license is stated |
|---|---|---|---|---|
| [Sleepium](https://github.com/ha7gawa/sleepium) | Copyright (C) 2026 ha7gawa | branch `1.20.1-forge`, commit `eefdb9c`, version 1.4.20 | LGPL-3.0-only | [LICENSE](LICENSE), [COPYING](COPYING) |
| [Emberbium](https://github.com/shuttheirprayer/Emberbium) | Misanthropy (GitHub: shuttheirprayer) | commit `90eb27e` | LGPL-3.0 | `embium/COPYING`, `embium/COPYING.LESSER` |

Emberbium is a fork of [Embeddium](https://github.com/FiniteReality/embeddium) by embeddedt, the Forge port of
[Sodium](https://github.com/CaffeineMC/sodium) by JellySquid and the CaffeineMC contributors. Embium also keeps the
credits of those projects to Asek3 and NanoLive. Each mod keeps the license of the work it is based on.

## Changes

| Date | Change |
|---|---|
| 2026-12-07 | New mod id `sleepiumcontinued`, new name and version. The mod list says "unofficial" and credits the original author. Update check and issue links of the original project removed. In-game texts no longer ask for reports to the original project |
| 2026-12-08 | Own drawing runs without a shader pack and stands aside with one; two hooks hold back the shader mod's entity buffering and the fast part writer. Jobs shared with Embium go to Sleepium, each following its switch. Embium changed for this (`sleepium.takes`); Sleepium's sampler location lookup moved into Embium's `ShaderProgramMixin` (both LGPL-3.0) |
| 2026-12-10 | Two mods in one repository: Sleepium Continued no longer carries Embium. Embium is its own jar; Sleepium declares it as optional and keeps the parts that need it off without it. Embium is the shown name of the renderer based on Emberbium |
| 2026-12-10 | Resource loading: zip packs listed from a folder index, model files read in batches, mipmaps made in parallel, linked shaders kept on disk, loading screen and title screen without fades (on by default, not the vanilla look). Each has its own switch in the group "Resource loading" |
| 2026-12-10 | Speed-ups of other open-source mods merged in, listed below |
| 2026-12-12 | Embium ships without the icon and logo of Emberbium |

## Code from other projects

"Ported" means the code was taken and adapted. "Rewritten" means it was written anew while reading the original.
Released builds were read by decompiling them.

| Source | Version | License | Where the license is stated | Use and files |
|---|---|---|---|---|
| [Flerovium](https://github.com/MoePus/flerovium), MoePus | 1.2.19 for 1.20.1 | LGPL-3.0 | repository `LICENSE`, jar `mods.toml` | Ported into `embium/`: view-angle mask in `OcclusionCuller`, back faces of far models in `EntityRenderer`, `mixin/extras/culling` (far break particles, far sounds) |
| [Optimized Block Entities](https://github.com/maDU59/OptimisedBlockEntities), maDU59_ | 1.2.16 for 1.20.1 | LGPL-3.0-or-later | repository `LICENSE`, jar `mods.toml` | Ported into `embium/`: `extras/bakedbe`, `mixin/extras/bakedbe` |
| [SodiumExtras](https://github.com/txnimc/SodiumExtras), toni | 1.0.7 for 1.20.1 | LGPL, `LICENSE.md` says MIT | jar `mods.toml` says LGPL, repository `LICENSE.md` says MIT, repository `gradle.properties` says LGPL-3.0-only | Ported into `embium/`: `org/embeddedt/embeddium/extras`, `mixin/extras` |
| [SodiumLeafCulling](https://github.com/txnimc/SodiumLeafCulling), toni | `de9ec36`, 1.0.1 | MIT | repository `LICENSE.md` and `gradle.properties` | Rewritten into `embium/`: `extras/leaves`, `BlockOcclusionCache`, `BlockRenderer`, options |
| Reese's Sodium Options, FlashyReese | through Embeddium | MIT | `embium/src/main/resources/licenses/rso.txt` | Settings screen parts, already in Emberbium |
| [gbf / GeckoBetterFPS](https://github.com/MoePus/GeckoBetterFPS), MoePus | released 1.0.2 build | LGPL-3.0 in that build, LGPL-2.1 in the repository | jar `mods.toml` says LGPL 3.0, repository `LICENSE` is LGPL 2.1 | Ported: `dev/lull/merged/geofast`, `geomixin/GeoFast*Mixin` |
| Collections of Optimizations, Misanthropy. Its patches taken from Lomka by Starlev stay theirs | released 6.0.15 build | LGPL-3.0 | jar `mods.toml` | Ported: `dev/lull/merged/compat`, the speed-ups for other mods |
| [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast), RaphiMC | released 1.5.5 build | LGPL-3.0-or-later | repository `LICENSE` and `mods.toml` | Ported (screen element batching only): `dev/lull/merged/hudbatch`, `opt/HudBatch*Mixin` |
| [BiomeSpy](https://github.com/MoePus/BiomeSpy), MoePus | released 1.3.3 for 1.20.1 | LGPL-3.0-or-later | repository `LICENSE.txt` of branch `1.20.1` (the jar `mods.toml` says MIT) | Rewritten: `dev/lull/merged/biomespy`, `opt/BiomeSearch*` |
| [Alternate Current](https://github.com/SpaceWalkerRS/alternate-current), Space Walker | released 1.7.0 for 1.20.1 | MIT | jar `mods.toml`, licence file beside the code | Ported: `dev/lull/merged/alternatecurrent`, `opt/AlternateCurrent*Mixin` |
| [Structure Layout Optimizer](https://github.com/TelepathicGrunt/StructureLayoutOptimizer), TelepathicGrunt | released 1.20.1 build | MIT | repository `LICENSE.txt`, licence file beside the code | Ported: `dev/lull/merged/structurelayout`, `opt/StructureLayout*Mixin` |
| [Optimized Fullbright](https://github.com/tricube3/optimized_fullbright), tricube | released 1.20.1 build | MIT | repository `LICENSE`, jar `mods.toml` | Rewritten: `dev/lull/merged/fullbright`, `opt/Fullbright*Mixin` |
| [Particle Core](https://github.com/fzzyhmstrs/pc), fzzyhmstrs | released 1.20.1 build | MIT | repository `LICENSE` | Rewritten: `dev/lull/merged/particlecore`, `opt/ParticleCore*Mixin` (distance, count, type and potion limits) |
| [Clumps](https://github.com/jaredlll08/Clumps), Jaredlll08 | released 1.20.1 build | MIT | repository `LICENSE.md` | Rewritten: `opt/ClumpsOrbMixin` |
| [FastFurnace](https://github.com/Shadows-of-Fire/FastFurnace) and [FastWorkbench](https://github.com/Shadows-of-Fire/FastWorkbench), Brennan Ward | released 1.20.1 builds | MIT | repository `LICENSE` of each | Rewritten: `opt/FastFurnaceMixin`, `opt/FastWorkbench*Mixin` |
| [FastQuit](https://github.com/contariaa/FastQuit), KingContaria | released 1.20.1 build | MIT | repository `LICENSE` | Rewritten: `dev/lull/merged/fastquit`, `opt/FastQuit*Mixin` |
| [Ksyxis](https://github.com/VidTu/Ksyxis), VidTu | released 1.20.1 build | MIT | repository `LICENSE` | Rewritten: `opt/NoSpawnChunks*Mixin` |
| [BadOptimizations](https://github.com/imthosea/BadOptimizations), Thosea | released 3.0.1 build | ISC | repository `LICENSE` | Idea only, written anew: `dev/lull/optsupport/SkyBlend`, `opt/SkyBlend*Mixin` |

License texts travel inside the jars: `META-INF/licenses` in Sleepium Continued, `licenses` in Embium, beside the
LGPL-3.0 and GPL-3.0 texts.

## Ideas taken, no code copied

The code for these is our own. These mods showed that the speed-up is worth having.

| Mod | Its license (from its jar `mods.toml`) | What | Files (`src/main/java/dev/lull`) |
|---|---|---|---|
| lightspeed (CCr4ft3r, kltyton) | LGPL-3.0-or-later | zip listing index, shader program binary cache | `optsupport/ZipListing`, `opt/PackIndexMixin`, `optsupport/ShaderBinaryCache`, `opt/ShaderBinary*Mixin` |
| PackForge (Teenkung123) | MIT | fewer tasks for model parsing | `optsupport/BatchedExecutor`, `opt/ModelParseBatchMixin` |
| quick-pack (Drex) | GPL-3.0 in the 1.5.2 jar, MIT in the `LICENSE` of its 1.20.1 branch | parallel mipmaps | `opt/ParallelMipmapMixin` |
| quick-pack, PackForge | as above | no fade of the loading and title screens | `opt/LoadingFade*Mixin` |
| fism (maDU59_) | MIT | sign text, banner patterns, glint and framed maps left out of the shadow map | `opt/ShadowSkip*Mixin` |
| MapleMeshRender | MIT | particles behind the camera are not built | `opt/ParticleBehindCullMixin` |
| GeckoLib Animation Optimizer (Lord yelbegen) | All Rights Reserved | the pose of a far animated entity is kept for a moment, its idea and distances | `merged/geothrottle`, `geomixin/GeoThrottleMixin` |
