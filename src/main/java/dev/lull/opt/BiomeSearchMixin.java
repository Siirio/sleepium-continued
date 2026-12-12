package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.lull.merged.biomespy.ClimateFilter;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** /locate biome: a column whose climate no wanted biome is listed in is not asked for its biome. */
@Mixin(BiomeSource.class)
public abstract class BiomeSearchMixin {
    @WrapOperation(method = "findClosestBiome3d", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/BiomeSource;getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"))
    private Holder<Biome> sleep$onlyWhereItCanBe(BiomeSource source, int x, int y, int z, Climate.Sampler sampler,
            Operation<Holder<Biome>> original, @Local Set<Holder<Biome>> wanted, @Local(argsOnly = true) LevelReader level,
            @Share("column") LocalRef<ClimateFilter.Column> shared) {
        if (!(source instanceof MultiNoiseBiomeSource)) return original.call(source, x, y, z, sampler);
        ClimateFilter.Column column = shared.get();
        if (column == null) {
            column = new ClimateFilter.Column();
            column.filter = ClimateFilter.of(((BiomeSearchSourceAccessor) source).sleep$parameters(), wanted, () -> wanted, level);
            shared.set(column);
        }
        if (!column.known || column.x != x || column.z != z) {
            column.known = true;
            column.x = x;
            column.z = z;
            column.fits = column.filter.fits(sampler, x << 2, z << 2);
        }
        return column.fits ? original.call(source, x, y, z, sampler) : ClimateFilter.NO_BIOME;
    }
}
