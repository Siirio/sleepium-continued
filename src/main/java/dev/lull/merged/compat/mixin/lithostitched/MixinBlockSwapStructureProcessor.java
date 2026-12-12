package dev.lull.merged.compat.mixin.lithostitched;

import dev.lull.merged.compat.CompatConfig;
import dev.worldgen.lithostitched.worldgen.processor.BlockSwapStructureProcessor;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(
   value = {BlockSwapStructureProcessor.class},
   remap = false
)
public abstract class MixinBlockSwapStructureProcessor {
   @Shadow
   @Final
   private Map<ResourceLocation, ResourceLocation> blockSwapMap;
   @Unique
   private volatile Map<Block, Block> sleepc$resolvedSwaps;

   @Inject(
      method = {"m_7382_"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$fastBlockSwap(
      LevelReader level,
      BlockPos pos,
      BlockPos pivot,
      StructureBlockInfo relative,
      StructureBlockInfo current,
      StructurePlaceSettings settings,
      CallbackInfoReturnable<StructureBlockInfo> cir
   ) {
      if (CompatConfig.lithostitchedCacheBlockSwapMap) {
         Map<Block, Block> resolved = this.sleepc$resolvedSwaps;
         if (resolved == null) {
            resolved = new IdentityHashMap<>(this.blockSwapMap.size());

            for (Entry<ResourceLocation, ResourceLocation> swap : this.blockSwapMap.entrySet()) {
               if (BuiltInRegistries.BLOCK.containsKey(swap.getKey())) {
                  resolved.put((Block)BuiltInRegistries.BLOCK.get(swap.getKey()), (Block)BuiltInRegistries.BLOCK.get(swap.getValue()));
               }
            }

            this.sleepc$resolvedSwaps = resolved;
         }

         Block replacement = resolved.get(current.state().getBlock());
         cir.setReturnValue(
            replacement == null ? current : new StructureBlockInfo(current.pos(), replacement.withPropertiesOf(current.state()), current.nbt())
         );
      }
   }
}
