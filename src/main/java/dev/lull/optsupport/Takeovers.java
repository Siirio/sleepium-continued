package dev.lull.optsupport;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Jobs both Sleepium and Embium do, taken by Sleepium. Each follows its Sleepium switch, so switching it off gives the
 * job back to Embium. What Embium leaves out is handed to it in the property {@code sleepium.takes}: names of its mixins
 * below its mixin package, and the words {@code uniformskip}, {@code framefences}, {@code samplercache}, {@code posepool},
 * which its code asks for.
 * <p>
 * Since the ranking (ModPriority) Embium is first and keeps these jobs: the list is empty and ours are retired while Embium
 * is installed, unless {@code -Dsleep.arbiter.allowTakeovers=true} brings the takeover back.
 */
public final class Takeovers {
    private Takeovers() {}

    public static final String PROPERTY = "sleepium.takes";

    /** our mixins that do not give way when Embium's are the only ones in their way */
    private static final Set<String> BESIDE_EMBIUM = Set.of("AmbientParticleSkipMixin", "ForgeHudTextBatchMixin", "UniformDedupeMixin",
            "SpriteInterpolateMixin", "ShaderSamplerNamesMixin", "VertexSortDirectMixin",
            "QuadGpuMixin");   // (its putBulkData overloads are others than the two Embium adds)

    /**
     * Other mods whose mixins were read to change other spots of the same method than ours does, so ours stays beside
     * them. A mod not named here still makes ours give way. doAnimateTick: they hook the animateTick calls and the end of
     * the method; ours redirects only its getBiome call.
     */
    private static final java.util.Map<String, Set<String>> OTHER_SPOTS = java.util.Map.of(
            "AmbientParticleSkipMixin", Set.of("blueprint", "offgrid", "particlerain", "particular", "the_sift"));

    public static boolean standsBesideEmbium(String mixinSimpleName, Set<String> culpritMods) {
        Set<String> others = OTHER_SPOTS.getOrDefault(mixinSimpleName, Set.of());
        return BESIDE_EMBIUM.contains(mixinSimpleName) && !culpritMods.isEmpty()
                && culpritMods.stream().allMatch(mod -> mod.equals("embeddium") && embiumInstalled() || others.contains(mod));
    }

    private static volatile Boolean embium;

    /**
     * Whether the mod under the id "embeddium" is Embium, the build that reads {@link #PROPERTY} and leaves our jobs
     * out. Other Embeddium builds (Embeddium itself, Emberbium) keep their mixins, so ours must give way to them:
     * standing beside Emberbium's VertexBufferMixin crashed the game at start ("cannot inject into ... merged by").
     */
    static boolean embiumInstalled() {
        Boolean known = embium;
        if (known != null) return known;
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        var file = mods == null ? null : mods.getModFileById("embeddium");
        known = file != null && java.nio.file.Files.exists(file.getFile().findResource("org", "embeddedt", "embeddium", "render", "SleepiumTakeovers.class"));
        embium = known;
        return known;
    }

    /** @param on whether a switch (a system property) is on */
    public static List<String> embiumLeavesOut(Predicate<String> on) {
        List<String> out = new ArrayList<>();
        if (!ModPriority.takeoversAllowed()) return out;   // Embium is rank 1 (ModPriority): it keeps its own jobs
        if (on.test("lab.opt.UniformDedupeMixin")) out.addAll(List.of("features.shader.uniform.UniformMixin", "uniformskip"));
        if (on.test("lab.opt.SpriteInterpolateMixin")) out.add("features.textures.animations.upload.SpriteContentsInterpolationMixin");
        if (on.test("lab.opt.ShaderSamplerCacheMixin")) out.addAll(List.of("features.render.immediate.buffer_builder.VertexBufferMixin", "samplercache"));
        if (on.test("lab.gpu.framesInFlight.auto")) out.add("framefences");
        if (on.test("lab.opt.PoseStackPoolMixin")) out.add("posepool");
        return out;
    }

    /** Embium's mixin or word -> {target class, our mixin}: left to us only if ours really applies */
    private static final java.util.Map<String, String[]> REPLACEMENTS = java.util.Map.of(
            "features.shader.uniform.UniformMixin", new String[] {"com.mojang.blaze3d.shaders.Uniform", "dev.lull.opt.UniformDedupeMixin"},
            "uniformskip", new String[] {"com.mojang.blaze3d.shaders.Uniform", "dev.lull.opt.UniformDedupeMixin"},
            "features.textures.animations.upload.SpriteContentsInterpolationMixin",
            new String[] {"net.minecraft.client.renderer.texture.SpriteContents$InterpolationData", "dev.lull.opt.SpriteInterpolateMixin"},
            "features.render.immediate.buffer_builder.VertexBufferMixin",
            new String[] {"com.mojang.blaze3d.vertex.VertexBuffer", "dev.lull.opt.ShaderSamplerNamesMixin"});

    /**
     * False when our replacement gives way to a third mod. Embium asks while the mixin configs are prepared. It calls
     * this by name: the system properties must hold strings only (burningwave, inside The Impossible Library, casts every
     * value to String, and a function stored there crashed the game at start).
     */
    public static boolean applies(String what) {
        String[] ours = REPLACEMENTS.get(what);
        return ours == null || !MixinYield.wouldYield(ours[0], ours[1]);
    }

    static void announce() {
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        if (mods != null && mods.getModFileById("embeddium") != null && !embiumInstalled())
            System.out.println("[sleep/opt] the installed embeddium is not Embium: the parts that work with Embium stay off");
        System.setProperty(PROPERTY, String.join(",", embiumLeavesOut(Boolean::getBoolean)));
    }
}
