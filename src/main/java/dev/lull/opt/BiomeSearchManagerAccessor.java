package dev.lull.opt;

import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StructureManager.class)
public interface BiomeSearchManagerAccessor {
    @Accessor("structureCheck")
    StructureCheck sleep$structureCheck();
}
