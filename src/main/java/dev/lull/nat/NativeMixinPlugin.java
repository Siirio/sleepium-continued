package dev.lull.nat;

import dev.lull.optsupport.GameDefaults;
import dev.lull.optsupport.MixinTouch;
import dev.lull.optsupport.MixinYield;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * sleepium-native.mixins.json: the hooks that hand work to the Rust library. lab.native.noise (terrain noise in
 * batches) and lab.native.sections (the renderer's section walk, Embium) are on by default (defaults.txt). There is no
 * Java fallback: with a hook on, the game does not start unless the platform is Windows x86-64, the library loads, the
 * processor has x86-64-v3 and the self-test passes, and no other mod changes the noise code the kernels replace.
 * -Dlab.native.noise=false (or sections) is the one way to run without a hook: it is the player's own choice, not a
 * fallback. All of this is decided once, at startup, when the mixins are chosen.
 */
public final class NativeMixinPlugin implements IMixinConfigPlugin {
    /** What to do with one hook. */
    public enum Decision { INSTALL, SKIP, STOP_NO_LIBRARY, STOP_CONFLICT }

    /**
     * Switched off: SKIP. On with an unsupported platform or an unusable library: STOP_NO_LIBRARY. On, usable, and a
     * conflicting mod: STOP_CONFLICT. Else INSTALL.
     */
    public static Decision decide(boolean switchedOn, boolean supported, boolean libraryUsable, boolean conflict) {
        if (!switchedOn) return Decision.SKIP;
        if (!supported || !libraryUsable) return Decision.STOP_NO_LIBRARY;
        return conflict ? Decision.STOP_CONFLICT : Decision.INSTALL;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        GameDefaults.ensure();   // idempotent; first use that reads a flag (not in a static initializer: the class loads in a plain JVM)
        boolean on = switchedOn(mixinClassName)
                && (!mixinClassName.contains(".ShadowWalk") || shadowShapes());
        boolean supported = on && NativeLoader.supportedPlatform();
        // the library is loaded, and the other mods asked, only when the hook can matter
        boolean usable = supported && NativeLoader.available();
        String conflict = usable ? conflict(targetClassName, mixinClassName) : null;
        Decision decision = decide(on, supported, usable, conflict != null);
        switch (decision) {
            case INSTALL:
                return true;
            case SKIP:
                return false;
            case STOP_NO_LIBRARY:
                if (!supported) {
                    throw new NativeLoader.NativeRequiredException("Sleepium's native hook " + mixinClassName
                            + " is on and needs " + NativeLoader.PLATFORMS + ", this is " + System.getProperty("os.name") + " "
                            + System.getProperty("os.arch") + ". There is no Java fallback: use one of those, or switch the "
                            + "hook off with -D" + flag(mixinClassName) + "=false.");
                }
                NativeLoader.require("the native hook " + mixinClassName);   // throws with the reason
                throw new IllegalStateException("the native library is not usable: " + NativeLoader.failure());
            default:
                throw new IllegalStateException("Sleepium's native hook " + mixinClassName + " on " + targetClassName
                        + " is incompatible with " + conflict + ". There is no Java fallback and no give-way: remove that mod, "
                        + "or switch the hook off with -D" + flag(mixinClassName) + "=false.");
        }
    }

    /** Mod ids of the declared list that are installed, with their reason; null when none, else the reason text. */
    static String declaredConflict(java.util.function.Predicate<String> installed, java.util.stream.Stream<String> lines) {
        return lines.map(String::trim).filter(line -> !line.isEmpty() && !line.startsWith("#"))
                .map(line -> line.split("\t", 3)).filter(cols -> cols.length == 3 && installed.test(cols[0]))
                .map(cols -> "the mod " + cols[0] + " (it changes " + cols[1] + "; " + cols[2] + ")")
                .findFirst().orElse(null);
    }

    private static String conflict(String targetClassName, String mixinClassName) {
        if (!mixinClassName.endsWith("SectionWalkMixin")) {
            try (java.io.InputStream in = NativeMixinPlugin.class.getResourceAsStream("/assets/sleepium/native-conflicts.tsv");
                    java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(in,
                            java.nio.charset.StandardCharsets.UTF_8))) {
                String declared = declaredConflict(NativeMixinPlugin::installed, reader.lines());
                if (declared != null) return declared;
            } catch (java.io.IOException | RuntimeException e) {
                throw new IllegalStateException("cannot read the list of mods the native noise conflicts with", e);
            }
        }
        if (MixinYield.yields(targetClassName, mixinClassName) || MixinYield.needsYielded(mixinClassName)) return "another mod's mixin (see the log)";
        return noiseMathChanged(mixinClassName);
    }

    private static boolean installed(String modId) {
        var mods = net.minecraftforge.fml.loading.LoadingModList.get();
        return mods != null && mods.getModFileById(modId) != null;
    }

    private static String flag(String mixinClassName) {
        return sections(mixinClassName) ? "lab.native.sections" : "lab.native.noise";
    }

    private static final String SYNTH = "net/minecraft/world/level/levelgen/synth/";
    private static final String COLUMN = "net/minecraft/world/level/levelgen/NoiseChunk$NoiseInterpolator";

    /**
     * The kernels redo the noise maths in Rust, so another mod's mixin on any method they stand in for makes them give
     * way. Foreign mixins only: MixinTouch does not count this mod's own (NoiseMathMixin, NoiseMathWrapMixin and the
     * counter), which keep vanilla's doubles.
     */
    private static String noiseMathChanged(String mixinClassName) {
        String[][] methods;
        if (mixinClassName.endsWith("NoiseColumnMixin")) {
            if (MixinTouch.touched(COLUMN, "fillArray")) {
                return "the mod(s) " + MixinTouch.who(COLUMN, "fillArray") + ", whose mixin changes NoiseInterpolator.fillArray";
            }
            methods = new String[][] {{"BlendedNoise", "compute"}, {"NormalNoise", "getValue"}, {"PerlinNoise", "getValue"},
                    {"PerlinNoise", "wrap"}, {"ImprovedNoise", "noise"}, {"ImprovedNoise", "sampleAndLerp"}};
        } else if (mixinClassName.endsWith("BlendedNoiseBatchMixin")) {
            methods = new String[][] {{"BlendedNoise", "compute"}, {"PerlinNoise", "wrap"}, {"ImprovedNoise", "noise"},
                    {"ImprovedNoise", "sampleAndLerp"}};
        } else if (mixinClassName.endsWith("NoiseNodeBatchMixin") || mixinClassName.endsWith("ShiftedNoiseBatchMixin")) {
            methods = new String[][] {{"NormalNoise", "getValue"}, {"PerlinNoise", "getValue"}, {"PerlinNoise", "wrap"},
                    {"ImprovedNoise", "noise"}, {"ImprovedNoise", "sampleAndLerp"}};
        } else {
            return null;
        }
        for (String[] method : methods) {
            if (MixinTouch.touched(SYNTH + method[0], method[1])) {
                return "the mod(s) " + MixinTouch.who(SYNTH + method[0], method[1]) + ", whose mixin changes "
                        + method[0] + "." + method[1];
            }
        }
        return null;
    }

    @Override
    public void onLoad(String mixinPackage) {
        GameDefaults.ensure();
        boolean supported = NativeLoader.supportedPlatform();
        MixinYield.prepass(mixinPackage, (target, mixin) -> supported && switchedOn(mixin));
        // Embium reads its section grid switch once, when its class loads, later than this: set it for our walk
        if (supported && Boolean.getBoolean("lab.native.sections") && System.getProperty("embeddium.sectionGrid") == null) {
            System.setProperty("embeddium.sectionGrid", "true");
        }
    }

    private static boolean switchedOn(String mixinClassName) {
        return Boolean.getBoolean(flag(mixinClassName));
    }

    private static boolean sections(String mixinClassName) {
        return mixinClassName.endsWith("SectionWalkMixin") || mixinClassName.contains(".ShadowWalk");
    }

    private static boolean shadowShapes() {
        return NativeMixinPlugin.class.getClassLoader()
                .getResource("me/jellysquid/mods/sodium/client/render/viewport/frustum/CullShape.class") != null
                && installed("oculus");
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
