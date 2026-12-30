# Notice

Sleepium Continued (mod id `sleepiumcontinued`) is an unofficial modified version of Sleepium for Minecraft 1.20.1
Forge, published by Siirio. The authors of the work it is based on do not make or support it. It was changed with heavy
AI help.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

## Original work

| Project | Copyright and author | Base | License | Where the license is stated |
|---|---|---|---|---|
| [Sleepium](https://github.com/ha7gawa/sleepium) | Copyright (C) 2026 ha7gawa | branch `1.20.1-forge`, commit `eefdb9c`, version 1.4.20 | LGPL-3.0-only | [LICENSE](LICENSE), [COPYING](COPYING) |

The work it is based on is LGPL-3.0-only; Sleepium Continued is GPL-3.0-only since it bundles Bons and Furious. Embium, the chunk renderer that goes with this mod, is a repository
of its own with its own notice: https://github.com/Siirio/embium.

## Changes

| Date | Change |
|---|---|
| 2026-12-07 | New mod id `sleepiumcontinued`, new name and version. The mod list says "unofficial" and credits the original author. Update check and issue links of the original project removed. In-game texts no longer ask for reports to the original project |
| 2026-12-08 | Own drawing runs without a shader pack and stands aside with one; two hooks hold back the shader mod's entity buffering and the fast part writer. Jobs shared with Embium go to Sleepium, each following its switch. Embium changed for this (`sleepium.takes`); Sleepium's sampler location lookup moved into Embium's `ShaderProgramMixin` (both LGPL-3.0) |
| 2026-12-10 | Two mods in one repository: Sleepium Continued no longer carries Embium. Embium is its own jar; Sleepium declares it as optional and keeps the parts that need it off without it. Embium is the shown name of the renderer based on Emberbium |
| 2026-12-10 | Resource loading: zip packs listed from a folder index, model files read in batches, mipmaps made in parallel, linked shaders kept on disk, loading screen and title screen without fades (on by default, not the vanilla look). Each has its own switch in the group "Resource loading" |
| 2026-12-10 | Speed-ups of other open-source mods merged in, listed below |
| 2026-12-12 | Embium moved to its own repository |
| 2026-12-30 | Embium is now required on the client (before: optional). A chat message on the first world joined names installed mods whose work Sleepium or Embium already does |
| 2026-12-30 | MixinSquared 0.3.6-beta.1 (Bawnorton, MIT, `LICENSE_MixinSquared` inside its jar) now travels unchanged inside the jar: without it the bundled Bons and Furious could not be kept off a shared method and the game stopped at launch unless another mod brought the library |

## Code from other projects

"Ported" means the code was taken and adapted. "Rewritten" means it was written anew while reading the original.
Released builds were read by decompiling them.

| Source | Version | License | Where the license is stated | Use and files |
|---|---|---|---|---|
| [gbf / GeckoBetterFPS](https://github.com/MoePus/GeckoBetterFPS), MoePus | released 1.0.2 build | LGPL-3.0 in that build, LGPL-2.1 in the repository | jar `mods.toml` says LGPL 3.0, repository `LICENSE` is LGPL 2.1 | Ported: `dev/lull/merged/geofast`, `geomixin/GeoFast*Mixin` |
| Collections of Optimizations, Misanthropy. Its patches taken from Lomka by Starlev stay theirs | released 6.0.15 build | LGPL-3.0 | jar `mods.toml` | Ported: `dev/lull/merged/compat`, the speed-ups for other mods |
| [ImmediatelyFast](https://github.com/RaphiMC/ImmediatelyFast), RaphiMC | released 1.5.5 build | LGPL-3.0-or-later | repository `LICENSE` and `mods.toml` | Ported: screen element batching (`dev/lull/merged/hudbatch`, `opt/HudBatch*Mixin`); map atlas, font atlas size, text lookup, buffer upload (`opt/If*Mixin`, `optsupport/MapAtlas`, `optsupport/FontAtlasSize`) |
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
| [FerriteCore](https://github.com/malte0811/FerriteCore), malte0811 | 6.0.1 for 1.20.1, commit `e123616` | MIT | repository `LICENSE`, licence file beside the code | Adapted: `dev/lull/merged/ferritecore/ModelCaches` (from `Deduplicator`), `ShapeDedup` (from `BlockStateCacheImpl` and the shape hashes), `ModelSides` (from `ModelSidesImpl`), `FerriteQuadMixin`, the selector cache lock (`FerriteMultiPartLockMixin`). Rewritten: the rest of `dev/lull/merged/ferritecore` (neighbour arrays after the idea of `FastMap`, property value views after the idea of `FastImmutableMapDefiner`, shared state data, model strings) |
| [AllTheLeaks](https://github.com/pietro-lopes/AllTheLeaks), Uncandango | commit `5d6a882` | MIT | `gradle.properties` (`modLicense=MIT`), licence file beside the code | Rewritten: the leak and allocation fixes of `dev/lull/leaks` for the mods of the test packs |
| [zstd](https://github.com/facebook/zstd), Meta Platforms | 1.5.7, through the Rust crates zstd-sys 2.0.16 and zstd-safe 7.2.4 | BSD-3-Clause (crates: MIT or Apache-2.0) | the crates' licence files | Compiled unchanged into the native library for the optional zstd containers |

License texts travel inside the jar, in `META-INF/licenses`, beside the LGPL-3.0 and GPL-3.0 texts.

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
| Rust standard library (The Rust Project contributors) | MIT OR Apache-2.0 | linked into `sleepium_native.dll`, with the static Microsoft C runtime | `native/`, `natives/windows-x86_64/` in the jar |
| [zlib-rs](https://github.com/trifectatechfoundation/zlib-rs) (Trifecta Tech Foundation) 0.6.9 | Zlib | linked into `sleepium_native.dll`, unchanged | `native/src/zlib.rs` calls it; `META-INF/licenses/zlib-rs-LICENSE.txt` |
| Radium, the "radium-re-reforged" build (CaffeineMC Lithium; Asek3 and contributors; fork by bigenergy), 0.15.0 at 626588c | LGPL-3.0-only | the released jar, unchanged, bundled jar-in-jar; source: https://github.com/bigenergy/radium-reforged-patched | `META-INF/jarjar/` in the jar, `META-INF/licenses/radium-LICENSE.txt` |
| [Bons and Furious](https://github.com/BonsUnleashed/bons-and-furious), Copyright 2026 BonsUnleashed and contributors | 1.1.4 | GPL-3.0-only | jar `mods.toml`, `LICENSE` and `NOTICE.md` inside it | the released jar, unchanged, bundled jar-in-jar; source: https://github.com/BonsUnleashed/bons-and-furious/tree/v1.1.4. In `META-INF/jarjar/` in the jar; its own notices and target licenses are inside it |

Code taken from Bons and Furious (Copyright 2026 BonsUnleashed and contributors, GPL-3.0-only) into Sleepium's own classes: the reused render-thread vector of its `QuadVertices` in `dev/lull/geomixin/GeoFastQuadMixin.java` and `dev/lull/merged/geofast/QuadWriter.java` (2026-12-25).
