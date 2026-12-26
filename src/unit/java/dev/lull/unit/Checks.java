package dev.lull.unit;

import dev.lull.optsupport.BatchedExecutor;
import dev.lull.optsupport.DisabledGroups;
import dev.lull.optsupport.ShaderPack;
import dev.lull.optsupport.Takeovers;
import dev.lull.optsupport.ZipListing;
import dev.lull.TickTimer;
import dev.lull.GpuTimer;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Plain checks run by `gradlew unit`: a failed one ends the run with an error. */
public final class Checks {
    private Checks() {}

    private static Set<String> hard(String injector, String at, int priority) {
        org.objectweb.asm.tree.ClassNode cn = new org.objectweb.asm.tree.ClassNode();
        cn.name = "Foreign";
        var mixin = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
        mixin.values = java.util.List.of("priority", priority);
        cn.invisibleAnnotations = java.util.List.of(mixin);
        var m = new org.objectweb.asm.tree.MethodNode(0, "handler", "()V", null, null);
        var a = new org.objectweb.asm.tree.AnnotationNode(injector);
        a.values = new java.util.ArrayList<>(java.util.List.of("method", java.util.List.of("compute")));
        if (at != null) {
            var point = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
            point.values = java.util.List.of("value", at);
            a.values.add("at");
            a.values.add(java.util.List.of(point));
        }
        m.visibleAnnotations = java.util.List.of(a);
        cn.methods.add(m);
        Set<String> out = new java.util.HashSet<>();
        dev.lull.optsupport.MixinTouch.collectHard(cn, out);
        return out;
    }

    /** every row of the Compatibility page names a switch of CompatConfig: a row without one crashes Video Settings */
    private static void compatRows() throws Exception {
        try (java.io.InputStream in = Checks.class.getResourceAsStream("/assets/sleepium/compat.tsv")) {
            for (String line : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\r?\n")) {
                if (line.isEmpty() || line.startsWith("#")) continue;
                String key = line.split("\t", 2)[0];
                if (!dev.lull.merged.compat.CompatConfig.SPEC.getSpec().contains(key))
                    throw new AssertionError("compat.tsv lists a switch that CompatConfig does not define: " + key);
            }
        }
    }

    /** the one-write VarInt gives vanilla's bytes */
    private static void wireWrites() {
        java.util.SplittableRandom r = new java.util.SplittableRandom(1);
        io.netty.buffer.ByteBuf ours = io.netty.buffer.Unpooled.buffer(), vanilla = io.netty.buffer.Unpooled.buffer();
        int[] edges = {0, 1, 127, 128, 16383, 16384, 2097151, 2097152, 268435455, 268435456, Integer.MAX_VALUE, Integer.MIN_VALUE, -1};
        for (int i = 0; i < 100_000; i++) {
            int v = i < edges.length ? edges[i] : r.nextInt() >>> r.nextInt(32);
            dev.lull.net.WireWrites.varInt(ours.clear(), v);
            vanilla.clear();
            int rest = v;
            while ((rest & -128) != 0) {
                vanilla.writeByte(rest & 127 | 128);
                rest >>>= 7;
            }
            vanilla.writeByte(rest);
            check(ours.equals(vanilla), "VarInt bytes of " + v);
        }
    }

    public static void main(String[] args) throws Exception {
        compatRows();
        wireWrites();
        // which foreign injectors a wrappable overwrite of ours stands under
        check(hard("Lorg/spongepowered/asm/mixin/injection/Inject;", "HEAD", 1000).isEmpty(), "inject at head wraps");
        check(hard("Lorg/spongepowered/asm/mixin/injection/Inject;", "RETURN", 1000).isEmpty(), "inject at return wraps");
        check(hard("Lorg/spongepowered/asm/mixin/injection/Inject;", "INVOKE", 1000).contains("compute"), "inject at a call needs the body");
        check(hard("Lorg/spongepowered/asm/mixin/injection/Inject;", "TAIL", 1000).contains("compute"), "the last return differs by body");
        check(hard("Lorg/spongepowered/asm/mixin/injection/Redirect;", "HEAD", 1000).contains("compute"), "a redirect needs the body");
        check(hard("Lorg/spongepowered/asm/mixin/injection/Inject;", "HEAD", 100).contains("compute"), "not above our priority");
        check(hard("Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;", null, 1000).isEmpty(), "a method wrapper wraps");

        // two calls of one name in one method are one call only with the same owner and signature
        String mailbox = dev.lull.optsupport.MixinTouch.callSite("Lnet/minecraft/util/thread/ProcessorMailbox;create(Ljava/util/concurrent/Executor;Ljava/lang/String;)Lnet/minecraft/util/thread/ProcessorMailbox;");
        String randomState = dev.lull.optsupport.MixinTouch.callSite("Lnet/minecraft/world/level/levelgen/RandomState;create(Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;Lnet/minecraft/core/HolderGetter;J)Lnet/minecraft/world/level/levelgen/RandomState;");
        check(mailbox.startsWith("create|net/minecraft/util/thread/ProcessorMailbox|(Ljava/util/concurrent/Executor;"), "call site: " + mailbox);
        check(!dev.lull.optsupport.MixinTouch.sameCall(mailbox, randomState), "another owner's create is another call");
        check(dev.lull.optsupport.MixinTouch.sameCall(mailbox, mailbox), "the same call");
        check(dev.lull.optsupport.MixinTouch.sameCall(mailbox, "create"), "a bare name may be any owner's");
        check(dev.lull.optsupport.MixinTouch.sameCall(mailbox, dev.lull.optsupport.MixinTouch.callSite("create")), "a target without owner and signature too");
        check(!dev.lull.optsupport.MixinTouch.sameCall(mailbox, "createX"), "another name");
        check(dev.lull.optsupport.MixinTouch.sameCall(mailbox, dev.lull.optsupport.MixinTouch.callSite("net.minecraft.util.thread.ProcessorMailbox.create")), "a dotted owner");

        // the foliage pre-pass: allowed only when the pack keeps every opaque texel
        String vs = "#version 330 core\nvec2 _vert_tex_diffuse_coord;\nvoid _vert_init() { _vert_tex_diffuse_coord = a_TexCoord; }\nvoid main() { _vert_init(); }";
        String fs = "#version 330 core\nvoid main() { if (color.a <= 1.0E-5) {discard;} if (dither + 0.01 < snowFadeOut) discard; if (!(iris_FragData0.a > iris_currentAlphaTest)) { discard; } }";
        check(dev.lull.optsupport.FoliagePrepass.refusal(vs, fs) == null, "alpha discards and the snow layer fade");
        check(dev.lull.optsupport.FoliagePrepass.refusal(vs, fs + "if (dither > fog) discard;") != null, "a discard by distance");
        check(dev.lull.optsupport.FoliagePrepass.refusal("void main() {}", fs) != null, "unknown vertex layout");
        check(dev.lull.optsupport.FoliagePrepass.refusal(vs, fs + "gl_FragDepth = 1.0;") != null, "written depth");
        {
            var box = new net.minecraft.world.phys.AABB(10, 0, 0, 11, 1, 1);
            var eye = new net.minecraft.world.phys.Vec3(0.5, 0.5, 0.5);
            var wall = new net.minecraft.world.phys.AABB(5, 0, 0, 6, 1, 1);
            check(dev.lull.optsupport.adaptive.OpaqueOcclusion.covers(wall, eye, box, 0), "behind a wall");
            check(!dev.lull.optsupport.adaptive.OpaqueOcclusion.covers(wall, eye, box.move(0, 1, 0), 0), "visible edge");
            check(!dev.lull.optsupport.adaptive.OpaqueOcclusion.covers(null, eye, box, 0), "open air");
            check(!dev.lull.optsupport.adaptive.OpaqueOcclusion.covers(wall.move(10, 0, 0), eye, box, 0), "wall behind target");
        }
        {
            var policy = new dev.lull.optsupport.ShadowReuse();
            for (int i = 0; i < 4; i++) {
                check(!policy.bypass(i), "initial shadow sampling");
                policy.record(false, i);
            }
            check(policy.bypass(4), "changing meshes use native frustum");
            check(!policy.bypass(4), "stable terrain retries cache immediately");
            for (int i = 0; i < 4; i++) policy.record(false, i);
            for (int i = 4; i < 16; i++) check(policy.bypass(i), "bounded native interval");
            check(!policy.bypass(16), "retry after burst");
            for (int i = 0; i < 4; i++) policy.record(false, i);
            policy.reset();
            check(!policy.bypass(99), "pipeline reset");
        }
        check(dev.lull.optsupport.ShadowTerrainCache.inBox(96, 64, 0, 0, 70, 0, 116), "a section inside the shadow box");
        check(!dev.lull.optsupport.ShadowTerrainCache.inBox(144, 64, 0, 0, 70, 0, 116), "a chunk arriving at the edge of the render distance");
        String rewritten = dev.lull.optsupport.FoliagePrepass.vertex(vs);
        check(rewritten.contains("_vert_tex_diffuse_coord = a_TexCoord; sleep_uv = _vert_tex_diffuse_coord;")
                && rewritten.indexOf("out vec2 sleep_uv;") < rewritten.indexOf("void _vert_init()"), "vertex hands on the coordinate");
        check(dev.lull.optsupport.FoliagePrepass.fragment("#version 330 core\nvoid main() {}").startsWith("#version 330 core\nuniform"), "fragment keeps the version");

        // the four groups Emberlens 1.8.12 switches off
        Set<String> off = Set.of("mixin.features.render.world.sky", "mixin.features.render.entity.fast_render",
                "mixin.features.render.entity.cull", "mixin.features.render.gui.font");
        check(DisabledGroups.covers(off, "features.render.world.sky.ClientLevelMixin"), "sky group");
        check(DisabledGroups.covers(off, "features.render.entity.fast_render.ModelPartMixin"), "fast_render group");
        check(DisabledGroups.covers(off, "features.render.entity.cull.EntityRendererMixin"), "cull group");
        check(DisabledGroups.covers(off, "features.render.gui.font.GlyphRendererMixin"), "font group");
        check(!DisabledGroups.covers(off, "features.render.world.ClientLevelMixin"), "a sibling outside the group stays");
        check(!DisabledGroups.covers(off, "features.render.entity.culling.OtherMixin"), "a longer name is another group");
        check(!DisabledGroups.covers(Set.of(), "features.render.world.sky.ClientLevelMixin"), "nothing switched off");
        // each takeover follows its own switch
        check(Takeovers.embiumLeavesOut(key -> false).isEmpty(), "all switches off: Embium keeps every job");
        check(Takeovers.embiumLeavesOut("lab.opt.SpriteInterpolateMixin"::equals).isEmpty(), "Embium is rank 1: it keeps every job by default");
        String prevTakeovers = System.getProperty("sleep.arbiter.allowTakeovers");
        System.setProperty("sleep.arbiter.allowTakeovers", "true");
        try {
            check(Takeovers.embiumLeavesOut("lab.opt.SpriteInterpolateMixin"::equals)
                    .equals(java.util.List.of("features.textures.animations.upload.SpriteContentsInterpolationMixin")), "one switch, one job");
        } finally {
            if (prevTakeovers == null) System.clearProperty("sleep.arbiter.allowTakeovers");
            else System.setProperty("sleep.arbiter.allowTakeovers", prevTakeovers);
        }
        installedRenderer(false);
        check(!Takeovers.standsBesideEmbium("UniformDedupeMixin", Set.of("embeddium")), "another build under its id: gives way");
        installedRenderer(true);
        check(Takeovers.standsBesideEmbium("UniformDedupeMixin", Set.of("embeddium")), "Embium alone in the way: stays");
        check(!Takeovers.standsBesideEmbium("UniformDedupeMixin", Set.of("embeddium", "other")), "another mod too: gives way");
        check(!Takeovers.standsBesideEmbium("EntityCullNoAllocMixin", Set.of("embeddium")), "not a taken job: gives way");

        check(Takeovers.standsBesideEmbium("QuadGpuMixin", Set.of("embeddium")), "quad drawing stays beside Embium");
        check(Takeovers.standsBesideEmbium("AmbientParticleSkipMixin", Set.of("embeddium", "offgrid", "particlerain", "particular")),
                "ambient particles stay beside mods that change other spots");
        check(!Takeovers.standsBesideEmbium("AmbientParticleSkipMixin", Set.of("embeddium", "unread")), "an unread mod: gives way");

        net.irisshaders.iris.api.v0.IrisApi.packInUse = false;
        check(!ShaderPack.on(), "no pack: own drawing runs");
        net.irisshaders.iris.api.v0.IrisApi.packInUse = true;
        check(ShaderPack.on(), "pack on: own drawing stands aside");
        zipListing();
        batchedExecutor();
        frameStatistics();
        schedulerClear();
        NativeChecks.run();
        dev.lull.nat.CipherChecks.run();
        Wave1Checks.run();
        NoiseKernelChecks.run();
        StartupChecks.run();
        EvidenceChecks.run();
        StateChecks.run();
        LeakChecks.run();
        AmbientChecks.run();
        TextureShareChecks.run();
        PaletteTickChecks.run();
        System.out.println("unit checks passed");
    }

    private static void schedulerClear() {
        dev.lull.optsupport.LabScheduler queue = new dev.lull.optsupport.LabScheduler();
        queue.add(10_000, 1);
        check(queue.takeDue(10_000) == 1, "scheduler initializes the old epoch");
        queue.endTick(10_000);
        queue.add(10_002, 2);
        queue.add(20_000, 3);
        check(queue.size() == 2, "old epoch has ring and heap entries");
        queue.clear();
        check(queue.size() == 0 && queue.added == 0 && queue.taken == 0, "clear resets pending counts and statistics");
        queue.add(2, 4);
        check(queue.takeDue(1) == dev.lull.optsupport.LabScheduler.NONE, "new epoch does not release a future entry");
        check(queue.takeDue(2) == 4, "clear permits an earlier game-time epoch");
        queue.endTick(2);
        check(queue.takeDue(20_001) == dev.lull.optsupport.LabScheduler.NONE, "clear discards old ring and heap entries");
        queue.clear();
        queue.clear();
        check(queue.size() == 0, "clear is safe when already empty");
    }

    private static void frameStatistics() {
        TickTimer.Stats empty = TickTimer.Stats.of(new long[0], 0);
        check(Double.isNaN(empty.onePercentLowFps()), "empty frames have no 1% low FPS");
        TickTimer.Stats single = TickTimer.Stats.of(new long[] {2_000_000}, 1);
        check(single.onePercentLowFps() == 500, "one frame: reciprocal duration");
        long[] frames = new long[101];
        java.util.Arrays.fill(frames, 1_000_000);
        frames[0] = 9_000_000;
        frames[1] = 3_000_000;
        TickTimer.Stats stats = TickTimer.Stats.of(frames, frames.length);
        check(stats.p99() == 3_000_000, "nearest-rank p99 of 101 frames");
        check(stats.slowestOnePercentMean() == 6_000_000, "ceil(1%) selects the two slowest frames");
        check(Math.abs(stats.onePercentLowFps() - 1000.0 / 6) < 1e-9, "1% low uses mean duration, not mean reciprocal");
        check(frames[0] == 9_000_000, "statistics do not reorder recorded frames");
        check(TickTimer.Stats.complete(131_072, 131_072, 131_072), "last capacity slot remains valid");
        check(!TickTimer.Stats.complete(131_073, 131_072, 131_072), "first overflow invalidates coverage");
        check(!TickTimer.Stats.complete(1, 0, 131_072), "missing frame invalidates coverage");
        check(Float.isNaN(GpuTimer.frameMs(0)), "GPU frame is missing before any query");
        check(Float.isNaN(GpuTimer.latMs(0)), "GPU latency is missing before any query");
        check(Float.isNaN(GpuTimer.frameMs(131_072)), "GPU capacity overflow stays missing");
        boolean rejected = false;
        try {
            TickTimer.Stats.of(new long[1], 2);
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "sample count cannot exceed its array");
    }

    /** the indexed listing of a zip gives what a walk over the whole zip gives, in the same order */
    private static void zipListing() throws IOException {
        Path file = Files.createTempFile("listing", ".zip");
        try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
            for (String name : new String[] {"pack.mcmeta", "assets/", "assets/b/textures/block/z.png", "assets/a/textures/", "assets/a/textures/x.png",
                    "assets/a/textures2/y.png", "assets/a/models/m.json", "assets/a/textures/block/a.png", "assets//c/odd.txt", "assets/a//textures/e.png",
                    "assets/d", "data/a/recipes/r.json", "assets/B/textures/u.png"}) {
                zip.putNextEntry(new ZipEntry(name));
                zip.closeEntry();
            }
        }
        try (ZipFile zip = new ZipFile(file.toFile())) {
            ZipListing listing = ZipListing.of(zip, zip::entries);
            check(ZipListing.of(zip, zip::entries) == listing, "one listing per open zip");
            for (String prefix : new String[] {"assets/a/textures/", "assets/a/textures/block/", "assets/b/textures/", "assets/a//",
                    "assets/a/models/", "data/a/recipes/", "assets/a/none/", "assets/none/textures/"})
                check(under(listing.under(prefix), prefix).equals(under(zip.entries(), prefix)), "the same files under " + prefix);
            for (String top : new String[] {"assets", "data"})
                check(namespaces(listing.namespaceHeads(), top).equals(namespaces(zip.entries(), top)), "the same namespaces under " + top);
        } finally {
            Files.delete(file);
        }
    }

    private static List<String> under(Enumeration<? extends ZipEntry> entries, String prefix) {
        List<String> names = new ArrayList<>();
        for (ZipEntry e : Collections.list(entries)) if (!e.isDirectory() && e.getName().startsWith(prefix)) names.add(e.getName());
        return names;
    }

    /** vanilla's rule: the second non-empty part of a name that starts with "top/" */
    private static Set<String> namespaces(Enumeration<? extends ZipEntry> entries, String top) {
        Set<String> found = new LinkedHashSet<>();
        for (ZipEntry e : Collections.list(entries)) {
            if (!e.getName().startsWith(top + "/")) continue;
            List<String> parts = new ArrayList<>(List.of(e.getName().split("/")));
            parts.removeIf(String::isEmpty);
            if (parts.size() > 1) found.add(parts.get(1));
        }
        return found;
    }

    private static void batchedExecutor() throws InterruptedException {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            BatchedExecutor batched = new BatchedExecutor(pool);
            CountDownLatch done = new CountDownLatch(40_000);
            for (int i = 0; i < 20_000; i++)
                batched.execute(() -> {
                    batched.execute(done::countDown);   // a task that submits another
                    done.countDown();
                });
            check(done.await(10, TimeUnit.SECONDS), "every batched task runs once");
        } finally {
            pool.shutdown();
        }
    }

    /** there is no mod list outside the game: say whether the renderer under the id embeddium is Embium */
    private static void installedRenderer(boolean embium) throws ReflectiveOperationException {
        var known = Takeovers.class.getDeclaredField("embium");
        known.setAccessible(true);
        known.set(null, embium);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }
}
