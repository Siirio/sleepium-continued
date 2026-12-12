package dev.lull.opt;

import com.llamalad7.mixinextras.sugar.Local;
import dev.lull.merged.structurelayout.LayoutRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** StructureLayoutPlacerMixin's placing: only the template's blocks inside the box being generated are processed. */
@Mixin(StructureTemplate.class)
public abstract class StructureLayoutTemplateMixin {
    @Redirect(method = "placeInWorld(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Lnet/minecraft/util/RandomSource;I)Z",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate$Palette;blocks()Ljava/util/List;"))
    private List<StructureTemplate.StructureBlockInfo> sleep$inBounds(StructureTemplate.Palette palette,
                                                                      @Local(ordinal = 0, argsOnly = true) BlockPos offset,
                                                                      @Local(ordinal = 0, argsOnly = true) StructurePlaceSettings settings) {
        return LayoutRules.inBounds(palette, offset, settings);
    }
}
