package dev.lull.unit;

import dev.lull.optsupport.BatchedExecutor;
import dev.lull.optsupport.DisabledGroups;
import dev.lull.optsupport.ShaderPack;
import dev.lull.optsupport.Takeovers;
import dev.lull.optsupport.ZipListing;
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

    public static void main(String[] args) throws Exception {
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
        check(Takeovers.embiumLeavesOut("lab.opt.SpriteInterpolateMixin"::equals)
                .equals(java.util.List.of("features.textures.animations.upload.SpriteContentsInterpolationMixin")), "one switch, one job");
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
        System.out.println("unit checks passed");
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
