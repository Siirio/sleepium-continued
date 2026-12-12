package dev.lull.merged.compat.mixin.distanthorizons;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import com.seibel.distanthorizons.common.wrappers.block.AbstractDhTintGetter_forge;
import com.seibel.distanthorizons.common.wrappers.block.BiomeWrapper_forge;
import com.seibel.distanthorizons.common.wrappers.block.BlockStateWrapper_forge;
import net.minecraft.world.level.ColorResolver;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {AbstractDhTintGetter_forge.class},
   remap = false
)
public abstract class MixinDhTintGetterBlend {
   @Shadow
   protected BlockStateWrapper_forge blockStateWrapper;
   @Unique
   private Object sleepc$memoBlockState;
   @Unique
   private Object sleepc$memoResolver;
   @Unique
   private Object sleepc$memoBiome;
   @Unique
   private int sleepc$memoColor;

   @WrapOperation(
      method = {"tryGetBlockTint(Lcom/seibel/distanthorizons/core/pos/blockPos/DhBlockPosMutable;Lnet/minecraft/world/level/ColorResolver;)I"},
      at = {@At(
         value = "INVOKE",
         target = "Lcom/seibel/distanthorizons/common/wrappers/block/AbstractDhTintGetter_forge;tryGetClientBiomeColor(Lnet/minecraft/world/level/ColorResolver;Lcom/seibel/distanthorizons/common/wrappers/block/BiomeWrapper_forge;)I"
      )},
      require = 0
   )
   private int sleepc$memoBlendedBiomeColor(
      AbstractDhTintGetter_forge self, ColorResolver colorResolver, BiomeWrapper_forge biomeWrapper, Operation<Integer> original
   ) {
      if (!CompatConfig.distanthorizonsMemoBiomeBlendColors) {
         return (Integer)original.call(new Object[]{self, colorResolver, biomeWrapper});
      } else if (biomeWrapper == this.sleepc$memoBiome && colorResolver == this.sleepc$memoResolver && this.blockStateWrapper == this.sleepc$memoBlockState) {
         return this.sleepc$memoColor;
      } else {
         int color = (Integer)original.call(new Object[]{self, colorResolver, biomeWrapper});
         this.sleepc$memoBiome = biomeWrapper;
         this.sleepc$memoResolver = colorResolver;
         this.sleepc$memoBlockState = this.blockStateWrapper;
         this.sleepc$memoColor = color;
         return color;
      }
   }
}
