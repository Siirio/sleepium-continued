"""The settings screen's catalogue: every engine flag of defaults.txt (plus the experimental ones below) with its group,
a one-line description taken from its class's javadoc, and the flag that really switches it when a plugin gates it
by another (OptMixinPlugin: "if (simple.equals("A") ...) on = ... lab.opt.X"). Writes
src/main/resources/assets/sleepium/options.tsv:
    key <TAB> group <TAB> default (true/false) <TAB> description <TAB> part of (flags, comma-separated; empty: its own)
Run after adding a flag:  python tools/gen_options.py

1.20.1: a flag whose class is still left out of the compile (port-pending.txt) is not listed - the screen shows what
this build can switch; it comes back when its part is ported and this runs again.
"""
import fnmatch
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(ROOT, 'src', 'main', 'java')
OUT = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'sleepium', 'options.tsv')

# first matching rule wins: (group, name regex)
GROUPS = [
    # names the patterns below would file under the wrong page
    ('worldgen', r'^noise$'),
    ('chunks', r'^sections$'),
    ('saving', r'^zlib$'),
    ('animation', r'^blend$'),
    ('loading', r'^(neighbors|propertymaps|facesturdy|predicates|multipart|modelstrings|modellists|shapes|quads)$'),
    ('compat', r'^compat$'),
    ('chunks', r'^(UploadBind|LazyChunkBuffer|tintBlend|viewAreaStrips|parallelLists|uboWindows)'),
    ('saving', r'^(listeners|EagerSaveScan|writeThrough|StoredRing)'),
    ('network', r'^(EarlyAnswers|StallHeartbeat)'),
    ('entities_render', r'^(SkullSetShare|ItemRendererSetBewlr)'),
    ('lighting', r'^ownThread'),
    ('entities_render', r'^particlecore'),
    ('worldgen', r'^structurelayout'),
    ('worldgen', r'^biomesearch'),
    ('animation', r'^geothrottle'),
    ('animation', r'^geofast'),
    ('lighting', r'^fullbright'),
    ('chunks', r'^hudbatch'),
    ('chunks', r'^skyblend'),
    ('loading', r'^(channelids|modpackindex|PackIndex|ModelParseBatch|ParallelMipmap|ShaderBinary|LoadingFade)'),
    ('ticks', r'^PartLoopSkip'),   # entity searches (client and server), not part drawing
    ('lighting', r'^(Light|ShaderLight|ClientLight)'),
    ('chunks', r'^(Chunk(Multi|Section|Shader|Upload)|Section(Layer|Lists|ModCount)|FrustumRegion|BlockMesh|VertexSort|SamplerUnit|Uniform|ShaderSampler|Frame|RenderCache|RenderCall|OverworldFog|AmbientParticle|ItemFrame|Texture|ParallelReload|ClientBiome|ClientChunkCacheBiome|GpuAnim|DebugScreen|ForgeHudText|ArmorResource|IrisDimension)'),
    ('entities_render', r'^(ShadowSkip|EntityBatch|ItemGpu|QuadGpu|Part|ParallelParticles|ModelPart|PoseStack|EntityCull|EntityLight|BlockEntityCull|Vec3FromRgb|WakesTexture|WhitecapColumn|ReLibPaired)'),
    ('animation', r'^(Geo|Molang|Keyframe|AnimStream)'),
    ('threads', r'^(MainReactor|Reactor|ParallelEntities|ParallelEntityTicks|LabPools|PersistentPools|MailboxBatch|ForgeBus|RenderPriority)'),
    ('network', r'^Net'),
    ('worldgen', r'^(Worldgen|GenScout|CubicSampler|ParallelWorldgen|StructurePlace|OffThreadEntity)'),
    ('saving', r'^(AsyncChunkSave|ChunkIo|ChunkCache|UnloadRecheck|AllocTrim|PoiColumn|SectionStorage|AutosaveOutsideLock)'),
    ('ticks', r'.'),   # the rest: server ticks, mobs, collisions, redstone, fluids, events
]

# test tools in defaults.txt that the jar leaves out (build.gradle's processResources filter)
TEST_TOOLS = {'NetLagMixin'}
# flags of the animation framework built on the engine (its mixins are not in this jar): nothing to switch here
FRAMEWORK_ONLY = {'GeoAnimMixin', 'GeoAnimControllerMixin', 'GeoAnimProcessorMixin', 'GeoMarkersMixin', 'KeyframeInternMixin'}
# meta flags: expanded into the individual ones at start (shown one by one instead)
META = {'universal'}

# flags that switch several mixins (no class of their own), described here
DESCRIPTIONS = {
    'noise': "Terrain noise is computed in batches by Sleepium's Rust library (Windows x86-64 with AVX2). The same terrain, bit for bit. The game does not start beside a mod that changes the same noise code, such as C2ME.",
    'sections': "Embium's search for the chunk sections to draw runs in Sleepium's Rust library. The same sections in the same order.",
    'AmbientCellSkip': 'exp/ambient-skip (client, with AmbientParticleSkipMixin): doAnimateTick also skips the biome lookup of a position whose biome can only come from chunk sections without ambient particles.',
    'channelids': 'The network library looks up the network adapters in the background while the game starts, so the first world join does not stop for it.',
    'modpackindex': "Files of mods' resource packs are looked up in an index of each jar's folders instead of asking the jar every time: faster resource loading and reloading, the same files. Not used beside ModernFix.",
    'neighbors': "A block keeps one list of its states instead of a table in every state (FerriteCore's idea): much less memory with many mods. Same behavior. Not applied while FerriteCore is installed.",
    'propertymaps': 'Block states with the same property values share one copy of them: less memory. Same behavior. Not applied while FerriteCore is installed.',
    'facesturdy': 'Block states whose faces can carry the same things share one record of it: less memory. Same behavior. Not applied while FerriteCore is installed.',
    'predicates': 'Equal conditions of multipart block models are made once: less memory. Same picture. Not applied while FerriteCore is installed.',
    'multipart': 'Block states made of the same parts share one multipart model: less memory. Same picture. Not applied while FerriteCore is installed.',
    'modelstrings': 'Equal variant texts in model names are kept once: less memory. Same behavior. Not applied while FerriteCore is installed.',
    'modellists': 'The face lists of finished block models are cut to their size: less memory. Same picture. Not applied while FerriteCore is installed.',
    'shapes': 'Block states with equal collision or face shapes share one copy: much less memory with many mods. Same behavior. Not applied while FerriteCore is installed.',
    'quads': 'Equal faces of block and item models keep their corner data once: less memory. Same picture. Not applied while FerriteCore is installed.',
    'compat': 'Speed-ups for other mods of the pack, as a whole. Off: none of the rows below does anything.',
    'ClientLightCallbackMixin': "Background light: the 'section changed' notices are recorded on the light thread and replayed on the render thread, so every hook on them still runs there.",
    'GeoCubesMixin': "Animated models' parts are drawn from video memory when possible, else the usual way.",
    'GeoParallelMixin': "Animated models are drawn on Sleepium's render workers (with entities on several threads): their model and animation formula work moves off the render thread.",
    'GeoPartsMixin': 'Animated model bones are drawn from video memory (with batched model parts): only their poses are sent each frame.',
    'MolangActorMixin': "Animation formulas' state is kept per drawing job, so entities drawn on several threads do not disturb each other.",
    'AnimStreamMixin': 'Animation files are read as a stream, one animation at a time: less memory while loading.',
    'MolangJitMixin': 'Every animation formula is compiled to machine code when it is loaded.',
    'MolangVariableMixin': 'Animation formula variables are kept per drawing job, so entities drawn on several threads get their own values.',
    'HoldEntityBufferingMixin': "Without a shader pack the shader mod's own entity batching is not started, so Sleepium's batching and part drawing can work.",
    'RenderCacheClockMixin': 'Drawing memory also moves the clock while it checks for animation, so renderers that animate by time are not taken for still ones.',
    'AutosaveOutsideLockMixin': "With another mod's improved autosave: the chunk saved while the game is idle is saved after its list is released, so loading never waits for it.",
    'WakesTexturePoolMixin': 'Water wake textures are reused instead of making new ones. The same picture.',
    'IrisDimensionShareMixin': 'With shaders: joining a world in the same dimension keeps the shader pipeline built at the title screen. A real dimension change still rebuilds it.',
    'nospawnchunks': 'No chunks are held loaded around the world spawn, so worlds open much faster. Farms and machines at spawn only run while a player is near them.',
    'fastquit': 'Leaving a world returns to the menu while it is still being saved. Opening a world and closing the game wait for the save to end.',
    'fastfurnace': 'A furnace whose input cannot be smelted no longer searches every recipe again and again. Same results, unless a furnace recipe from a mod looks at more than the input item.',
    'orderedrecipes': 'Search the current recipes in their original order without creating a stream per lookup.',
    'fastworkbench': 'Crafting grids try the recipe they made last before searching all of them, and the recipe book fills the grid with one search: shift-crafting is much faster with many mods. If two recipes fit the same grid, the one used before stays.',
    'structurelayout': 'Villages and other structures built from pieces are laid out much faster. The same seed gives the same structures as vanilla.',
    'biomesearch': 'Searching for a biome or a structure (/locate, eyes of ender, explorer maps) passes over places whose climate cannot hold it. A place right at a biome border can be missed, so the answer can differ from vanilla.',
    'geothrottle': 'Animated mobs farther than 32 blocks change their pose 20 times a second instead of every frame. Players, bosses and the mob you look at are not touched. Far animations look less smooth than in vanilla.',
    'geofast': 'Animated models of GeckoLib mobs and armour: only the bones in use are updated and walked, and their faces are written in one step. The picture is meant to be the same.',
    'fullbright': 'Full brightness: the whole world is lit and the game skips most of its own light work. Off until the G key turns it on. Looks very different from vanilla.',
    'hudbatch': 'The screen elements (hotbar, hearts, chat, boss bars, player list) are drawn in a few large batches instead of one piece at a time. The picture is meant to be the same; another mod\'s element drawn in between could layer differently.',
    'clumps': 'Experience orbs lying close together join into one and are picked up without the pause between orbs. The experience and mending are the same; there are fewer orbs and pickup sounds.',
    'skyblend': 'The sky and fog colour is blended from the biomes around you only at a biome border. Elsewhere the one colour there is taken: the same picture, less work each frame.',
    'particlecore': 'Particles farther away than the render distance are not built. How many particles there are can be limited further in config/sleepium.properties; without that it is as in vanilla.',
    'alternatecurrent': 'Redstone dust is updated as a whole network at once, with far fewer block updates: large redstone builds lag much less. The order of updates differs from vanilla, so a few contraptions that rely on it can behave differently.',
    'ShadowSkip': 'With a shader pack: sign text, banner patterns, enchantment glint and maps in item frames are left out of the shadow map. Without a shader pack nothing changes.',
    'LoadingFade': 'The loading screen goes away as soon as loading is done and the title screen appears at once, without the fades. Looks different from vanilla.',
    'FrustumRegionMixin': "Chunk sections in view picked from flat arrays instead of the occlusion graph's linked set: no stall when the camera turns at far view distances (32 chunks: 167 -> 1100 fps while turning), the same sections in the same order.",
    'QuadGpuMixin': "Baked models that block entities and other renderers write every frame (machines' moving parts: Immersive Engineering's crushers, turrets...) drawn from GPU memory: a pose per part instead of its vertices, the same picture. About 1.5-1.7x fps with hundreds of working machines.",
    'ItemGpuMixin': 'Items in the world (on the ground, in frames, in hands) drawn from GPU memory: a pose per item each frame instead of its vertices, no sorting of their quads. About 2x fps with a thousand dropped items.',
    'FrameGarbageMixin': 'The per-frame garbage fixes in one switch: fog colour, frustum and light checks of entities and block entities, item frames, memoized lookups - without allocating every frame.',
    'NetBulk': 'Large server data sent once by content hash: cached on the client\'s disk, resumed, deltas only, paced to the connection.',
    'NetCoalesce': 'A flush\'s packets sent as one frame of a per-connection compressed stream (clients with Sleepium only): 45-52 % fewer bytes on movement traffic.',
    'OffThreadEntity': 'Entities that a mod adds to the world from another thread (a mob spawn handler during world generation) go where they belong: into the chunk being generated, or onto the server thread. Mods that add entities the normal way are not affected.',
    'SleepMixin': 'Sleeping block entities: an idle block entity\'s tick is skipped (proven from its bytecode and observed) and woken at the exact tick vanilla would act.',
    'WorldgenAlloc': 'World generation without per-call allocation: noise, surface rules, ores, density functions and random sources reuse their buffers.',
    'WorldgenFeatureAlloc': 'Feature placement and joints without per-call allocation.',
    'WorldgenShare': 'World generation shares work between neighbouring chunks: biomes, coordinates, region noise and surface slices computed once.',
    'WorldgenSkip': 'World generation skips work that cannot change the result: aquifer cells, fills and the beardifier where nothing is near.',
    'ParticleGpuMixin': 'Particles drawn from compact records on the GPU instead of their vertices, with their light kept per block. Particle-heavy scenes (hundreds of working machines) about 2x fps; on an Intel N100 1.5 -> 53 fps.',
    'ParallelParticlesMixin': "Particles ticked on Sleepium's worker threads when their tick proves to touch only the particle itself; the rest tick as before.",
    'ParticleShapeMemoMixin': "Particles' block-shape questions answered once per tick and block instead of once per particle (with parallel particles).",
    'ParticleLightMemoMixin': "A particle's light read once per block position per frame (with the particle records).",
    'FireCheckLoopMixin': "Every entity's move checks the blocks around it for fire and lava without building a stream of positions: the same blocks, the same answer.",
    'FluidScanDryMixin': 'Entities skip the per-block fluid lookup when every chunk section around them holds no fluid at all: the same answer, no lookups.',
    'ParallelEntityTicksMixin': "Dropped items and other non-living entities tick on Sleepium's worker threads in long runs, each exactly as vanilla ticks it; their moves in the entity storage are made in order after the run. A pile of 2 500 items: client tick 13.1 -> 11.5 ms; on an Intel N100 42.6 -> 60.9 fps.",
    'ObservedModSleep': "Machines of mods whose tick the analysis cannot follow sleep while Sleepium sees them idle and wake on any change it observes: idle machines cost less. Checked exact on the mods we test; if a machine of some mod stops or misbehaves, turn this off and please tell us which one.",
    'ForgeHudTextBatchMixin': "Forge draws the F3 text a line at a time, each line sent to the graphics card on its own; with this on it is drawn in one batch, as vanilla Minecraft does: F3 open costs far less.",
    'SoundNoWaitMixin': "Sounds start without waiting for the sound thread to hand out a channel (a mod that works there - Sound Physics Remastered - held every frame up next to a crowd of mobs); when that thread is far behind a new sound is dropped, as the game drops one when no channel is free.",
    'DebugScreenCacheMixin': "The F3 debug screen's lines are gathered 10 times a second instead of every frame (its FPS line changes once a second anyway): opening F3 no longer costs a large part of your frame rate. sleep.f3.refreshMs sets the interval.",
    'ArmorResourceMemoMixin': "Forge works out each armour piece's texture path with text formatting for every mob in every frame; with this on it is worked out once per item, slot and layer and reused (items that choose their texture per stack or wearer are left as they are): crowds in armour draw faster.",
    'GpuAnim': "Animated textures (water, lava, fire, mods' animated blocks) change frames by a GPU copy instead of an upload from the CPU: less work on the render thread, the same picture.",
    'PartLoopSkipMixin': "Entity searches by a class no multipart piece can be (for example 'all players near here') skip Forge's loop over every dragon or boss piece. The same entities are found.",
    'WakesTexturePoolMixin': "Wakes (boat and swimming wakes): a wake's texture reuses one of a closed wake instead of asking the graphics driver for a new one each time. The same picture.",
    'WhitecapColumnMemoMixin': 'Whitecap (waves): a column with no light data yet or no chunk is looked up once per frame instead of on every ask. The same waves.',
    'ReLibPairedFastMixin': 'Astemir Re-Lib models with bloom: each model is written in bulk into the buffers of its bloom pair instead of vertex by vertex through the pair. The same bytes. Stands aside when a shader mod changes vertex writing.',
}

# GeoMixinPlugin's gates (a different shape from OptMixinPlugin's)
GEO_PART_OF = {'GeoModelWorkerMixin': ['GeoParallelMixin', 'ParallelEntitiesMixin'], 'MolangActorMixin': ['GeoParallelMixin', 'ParallelEntitiesMixin'],
               'MolangVariableMixin': ['GeoParallelMixin', 'ParallelEntitiesMixin'], 'KeyframeJournalMixin': ['GeoParallelMixin', 'ParallelEntitiesMixin'],
               'GeoTextureDimsMixin': ['GeoParallelMixin', 'ParallelEntitiesMixin'], 'GeoCubesMixin': ['GeoPartsMixin', 'PartBatchMixin']}

# off by default, shown in their groups (key, group, description); 1.20.1: lab.chunkmd.occlusion waits for chunk multi-draw
EXPERIMENTAL = [
    ('lab.voxel.stream', 'chunks', 'GPU terrain: chunk sections meshed on the graphics card from the blocks as the server sends them, far terrain as coarser cells (level of detail beyond 6 chunks, coarser again beyond 10). Less CPU per frame and fewer triangles: on an Intel N100 a flight 88 -> 166 fps. Near terrain looks the same; far terrain is simplified. Blocks whose look mods compute from the world are drawn the vanilla way. Stands aside (vanilla terrain) when another mod replaces the chunk renderer.'),
    ('lab.voxel.stream.lodNear', 'chunks', 'GPU terrain: level of detail closer (from 4 chunks, coarser from 8) - for weak graphics; the middle distance looks coarser.', 'lab.voxel.stream'),
    ('lab.voxel.stream.cone', 'chunks', 'GPU terrain: terrain toward the screen edges and behind goes coarse sooner. A few more fps; after a fast turn detail fills in over a moment.', 'lab.voxel.stream'),
    ('lab.prender.fieldFlow', 'threads', 'Entities next to mods that hook their drawing: at start Sleepium reads what such a mod passes from the entity dispatcher into the models; a mod that passes nothing a model reads no longer keeps every entity on the render thread, and what a worker read is checked again when the frame is put together. Up to a few seconds at start in large packs.', 'lab.opt.ParallelEntitiesMixin'),
]

ANNOTATIONS = r'(?:@[\w.]+(?:\((?:[^()]|\([^()]*\))*\))?\s*)*'


def pending_globs():
    globs = []
    for line in open(os.path.join(ROOT, 'port-pending.txt'), encoding='utf-8'):
        line = line.strip()
        if line and not line.startswith('#'):
            globs.append(line)
    return globs


def class_path(name):
    """the class's source path under src/main/java (forward slashes), or None"""
    for d, _, files in os.walk(SRC):
        if name + '.java' in files:
            return os.path.relpath(os.path.join(d, name + '.java'), SRC).replace(os.sep, '/')
    return None


# flags with no class of their own whose whole part is pending (GeoMixinPlugin's switches)
PENDING_META = {'GeoParallelMixin': 'dev/lull/geomixin/**', 'GeoPartsMixin': 'dev/lull/geomixin/**'}


def pending(name, globs):
    """whether the flag's class (Name or NameMixin) is left out of this build's compile"""
    if PENDING_META.get(name) in globs:
        return True
    for n in (name, name + 'Mixin'):
        path = class_path(n)
        if path is not None:
            return any(fnmatch.fnmatchcase(path, g.replace('**', '*')) for g in globs)
    return False


def javadoc_of(name):
    for d, _, files in os.walk(SRC):
        if name + '.java' in files:
            text = open(os.path.join(d, name + '.java'), encoding='utf-8').read()
            m = re.search(r'/\*\*((?:(?!\*/).)*)\*/\s*' + ANNOTATIONS + r'(?:public\s+)?(?:abstract\s+|final\s+)*(?:class|interface|enum)\s+' + name + r'\b',
                          text, re.S)
            if not m:
                return ''
            doc = re.sub(r'^\s*\*\s?', '', m.group(1), flags=re.M)
            doc = re.sub(r'\{@(?:code|link|linkplain)\s+([^}]*)\}', r'\1', doc)
            doc = re.sub(r'<[^>]+>', ' ', doc)
            doc = ' '.join(doc.split())
            s = re.match(r'(.+?[.!?])(\s|$)', doc)
            line = s.group(1) if s else doc
            return line[:300]
    return ''


def part_of_rules():
    """OptMixinPlugin's gates: [(names equal, name prefixes, flags)] in order (a later rule wins)"""
    text = open(os.path.join(SRC, 'dev', 'lull', 'opt', 'OptMixinPlugin.java'), encoding='utf-8').read()
    rules = []
    for m in re.finditer(r'if \(((?:[^;{])*?)\)\s*(?://[^\n]*)?\s*on\s*\|?=\s*([^;]*);', text, re.S):
        cond, expr = m.group(1), m.group(2)
        eq = re.findall(r'simple\.equals\("(\w+)"\)', cond)
        pre = re.findall(r'simple\.startsWith\("(\w+)"\)', cond)
        flags = [f for f in re.findall(r'getBoolean\("lab\.opt\.(\w+)"\)', expr) if f != 'all']
        if (eq or pre) and flags:
            rules.append((eq, pre, flags))
    return rules


def part_of(name, rules):
    if name in GEO_PART_OF:
        return GEO_PART_OF[name]
    found = None
    for eq, pre, flags in rules:
        if name in eq or any(name.startswith(p) for p in pre):
            found = flags
    if not found or name in found:
        return []
    return found


def label_id(key):
    """SleepOptions.Option.shortName(): the part of a switch's language keys"""
    if not key.startswith('lab.opt.'):
        return key
    n = key.rsplit('.', 1)[-1]
    return n[:-5] if n.endswith('Mixin') and len(n) > 5 else n


def read_labels():
    labels = {}
    for line in open(os.path.join(ROOT, 'tools', 'labels.tsv'), encoding='utf-8'):
        if line.strip() and not line.startswith('#'):
            c = line.rstrip('\n').split('\t')
            labels[c[0]] = c[1:]
    return labels


def write_lang(labels):
    """the sleepium.opt.* keys of the language files, from tools/labels.tsv (other keys are kept)"""
    for i, lang in enumerate(('en_us', 'ru_ru')):
        path = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'sleepium', 'lang', lang + '.json')
        text = open(path, 'rb').read().decode('utf-8')
        end = '\r\n' if '\r\n' in text else '\n'
        kept = [l for l in text.rstrip().rstrip('}').rstrip().split(end) if not l.lstrip().startswith('"sleepium.opt.')]
        kept[-1] = kept[-1].rstrip(',') + ','
        new = []
        for name, c in labels.items():
            new.append('  "sleepium.opt.%s": %s' % (name, json.dumps(c[i], ensure_ascii=False)))
            if len(c) > 2:
                new.append('  "sleepium.opt.%s.tip": %s' % (name, json.dumps(c[2 + i], ensure_ascii=False)))
        out = end.join(kept) + end + (',' + end).join(new) + end + '}' + end
        json.loads(out)
        open(path, 'wb').write(out.encode('utf-8'))


def main():
    rules = part_of_rules()
    globs = pending_globs()
    rows = []
    skipped = []
    for line in open(os.path.join(ROOT, 'defaults.txt'), encoding='utf-8'):
        line = line.strip()
        if not line.startswith('-D') or '=' not in line:
            continue
        key, value = line[2:].split('=', 1)
        name = key.rsplit('.', 1)[-1]
        if name in TEST_TOOLS or name in FRAMEWORK_ONLY or name in META:
            continue
        if pending(name, globs):
            skipped.append(name)
            continue
        group = next(g for g, rx in GROUPS if re.search(rx, name))
        desc = DESCRIPTIONS.get(name) or javadoc_of(name) or javadoc_of(name + 'Mixin')
        rows.append((key, group, value, desc, ','.join('lab.opt.' + f for f in part_of(name, rules))))
    for key, group, desc, *part in EXPERIMENTAL:   # (key, group, description[, the flag it is part of])
        rows.append((key, group, 'false', desc, part[0] if part else ''))
    labels = read_labels()
    rows = [r + (('1',) if len(labels.get(label_id(r[0]), ())) > 2 else ('',)) for r in rows]
    write_lang(labels)
    unlabelled = [label_id(r[0]) for r in rows if label_id(r[0]) not in labels]
    print(f'without a plain name: {len(unlabelled)} {unlabelled}')
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        for r in rows:
            f.write('\t'.join(c.replace('\t', ' ').replace('\n', ' ') for c in r) + '\n')
    counts = {}
    for r in rows:
        counts[r[1]] = counts.get(r[1], 0) + 1
    missing = [r[0] for r in rows if not r[3]]
    governed = sum(1 for r in rows if r[4])
    print(f'{len(rows)} options -> {OUT}; groups {counts}; switched by another flag: {governed}; without a description: {len(missing)} {missing}')
    print(f'left out (pending on 1.20.1): {len(skipped)} {skipped}')


if __name__ == '__main__':
    sys.exit(main())
