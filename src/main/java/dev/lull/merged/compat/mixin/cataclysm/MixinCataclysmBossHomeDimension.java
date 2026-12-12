package dev.lull.merged.compat.mixin.cataclysm;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.LLibrary_Boss_Monster", "com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.IABossMonsters.IABoss_monster"},
   remap = false
)
public abstract class MixinCataclysmBossHomeDimension {
   @Unique
   private String sleepc$homeDimString;
   @Unique
   private ResourceLocation sleepc$homeDimLocation;
   @Unique
   private ResourceKey<?> sleepc$homeKeyRegistry;
   @Unique
   private ResourceLocation sleepc$homeKeyLocation;
   @Unique
   private ResourceKey<?> sleepc$homeKey;

   @WrapOperation(
      method = {"ReturnToHome"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/resources/ResourceLocation;m_135820_(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"
      )},
      require = 0
   )
   private ResourceLocation sleepc$cachedParse(String dimStr, Operation<ResourceLocation> original) {
      if (!CompatConfig.cataclysmCacheHomeDimension) {
         return (ResourceLocation)original.call(new Object[]{dimStr});
      } else if (dimStr != null && dimStr == this.sleepc$homeDimString) {
         return this.sleepc$homeDimLocation;
      } else {
         ResourceLocation parsed = (ResourceLocation)original.call(new Object[]{dimStr});
         this.sleepc$homeDimString = dimStr;
         this.sleepc$homeDimLocation = parsed;
         return parsed;
      }
   }

   @WrapOperation(
      method = {"ReturnToHome"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/resources/ResourceKey;m_135785_(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/resources/ResourceKey;"
      )},
      require = 0
   )
   private ResourceKey sleepc$cachedKey(ResourceKey registry, ResourceLocation location, Operation<ResourceKey> original) {
      if (!CompatConfig.cataclysmCacheHomeDimension) {
         return (ResourceKey)original.call(new Object[]{registry, location});
      } else if (location != null && location == this.sleepc$homeKeyLocation && registry == this.sleepc$homeKeyRegistry) {
         return this.sleepc$homeKey;
      } else {
         ResourceKey key = (ResourceKey)original.call(new Object[]{registry, location});
         this.sleepc$homeKeyRegistry = registry;
         this.sleepc$homeKeyLocation = location;
         this.sleepc$homeKey = key;
         return key;
      }
   }
}
