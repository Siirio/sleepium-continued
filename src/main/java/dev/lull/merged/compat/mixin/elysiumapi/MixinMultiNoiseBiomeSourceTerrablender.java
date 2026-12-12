package dev.lull.merged.compat.mixin.elysiumapi;

import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.ElysiumReplacement;
import net.jadenxgamer.elysium_api.impl.biome.ElysiumBiomeSource;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.Climate.ParameterList;
import net.minecraft.world.level.biome.Climate.Sampler;
import net.minecraft.world.level.biome.Climate.TargetPoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import terrablender.worldgen.IExtendedParameterList;

@Mixin(
   value = {MultiNoiseBiomeSource.class},
   priority = 996
)
public abstract class MixinMultiNoiseBiomeSourceTerrablender {
   @Shadow
   private ParameterList<Holder<Biome>> parameters() {
      throw new AssertionError();
   }

   @Inject(
      method = {"getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void sleepc$replaceOnce(int x, int y, int z, Sampler sampler, CallbackInfoReturnable<Holder<Biome>> cir) {
      if ((Object)this instanceof ElysiumBiomeSource source && source.getDimension() != null) {
         RegistryAccess access = ElysiumReplacement.access();
         if (access != null) {
            ParameterList<Holder<Biome>> parameters = this.parameters();
            boolean terrablender = parameters instanceof IExtendedParameterList<?> extended && extended.isInitialized();
            TargetPoint target = sampler.sample(x, y, z);
            Holder<Biome> current = terrablender
               ? (Holder)((IExtendedParameterList)parameters).findValuePositional(target, x, y, z)
               : (Holder)parameters.findValue(target);
            if (current != null) {
               Holder<Biome> replaced = ElysiumReplacement.replace(x, z, current, source.getDimension(), source.getWorldSeed(), access);
               if (!replaced.equals(current) || terrablender && CompatConfig.elysiumapiResolveBiomeOnce) {
                  cir.setReturnValue(replaced);
               }
            }
         }
      }
   }
}
