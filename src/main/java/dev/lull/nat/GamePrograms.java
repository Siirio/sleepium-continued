package dev.lull.nat;

import dev.lull.optsupport.MixinTouch;
import java.nio.ByteBuffer;
import net.minecraft.util.CubicSpline;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** {@link DensityColumn}'s view of the running game: the programs the noises carry, and which nodes mods changed. */
public final class GamePrograms implements DensityColumn.Programs {
    public static final GamePrograms INSTANCE = new GamePrograms();

    private static final ClassValue<Boolean> CHANGED = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            String name = type.getName().replace('.', '/');
            // the spline maths: the points' search and interpolation (DensityColumn emits SPLINE instructions from it)
            if (type == CubicSpline.Multipoint.class) {
                return MixinTouch.touched(name, "apply") || MixinTouch.touched(name, "findIntervalStart")
                        || MixinTouch.touched(name, "linearExtend");
            }
            if (type == CubicSpline.Constant.class || type == DensityFunctions.Spline.Coordinate.class) {
                return MixinTouch.touched(name, "apply");
            }
            if (type == Mth.class) return MixinTouch.touched(name, "lerp") || MixinTouch.touched(name, "binarySearch");
            return MixinTouch.touched(name, "compute") || MixinTouch.touched(name, "fillArray");
        }
    };

    private GamePrograms() {}

    /** Whether another mod's mixin changes what this density function computes. */
    public static boolean changed(Class<?> node) {
        return CHANGED.get(node);
    }

    @Override
    public ByteBuffer normal(NormalNoise noise) {
        return ((ProgrammedNoise) noise).sleep$program();
    }

    @Override
    public ByteBuffer blended(BlendedNoise noise) {
        return ((ProgrammedNoise) noise).sleep$program();
    }
}
