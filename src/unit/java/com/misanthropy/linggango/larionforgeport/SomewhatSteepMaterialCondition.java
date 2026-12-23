package com.misanthropy.linggango.larionforgeport;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.SurfaceRules;

/** Developer check only: {@code larionforgeport:somewhat_steep}. It is a surface rule condition, so the density check only needs it to decode; it never holds here. */
public enum SomewhatSteepMaterialCondition implements SurfaceRules.ConditionSource {
    INSTANCE;

    public static final KeyDispatchDataCodec<SomewhatSteepMaterialCondition> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

    @Override
    public KeyDispatchDataCodec<? extends SurfaceRules.ConditionSource> codec() {
        return CODEC;
    }

    @Override
    public SurfaceRules.Condition apply(SurfaceRules.Context context) {
        return () -> false;
    }
}
