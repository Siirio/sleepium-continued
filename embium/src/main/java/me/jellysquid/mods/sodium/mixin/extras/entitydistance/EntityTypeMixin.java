package me.jellysquid.mods.sodium.mixin.extras.entitydistance;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.EmbyTools;
import org.embeddedt.embeddium.extras.SodiumExtras;
import org.embeddedt.embeddium.extras.foundation.entitydistance.IWhitelistCheck;

@Mixin({EntityType.class})
public abstract class EntityTypeMixin implements IWhitelistCheck {
   @Unique
   private static final Marker e$IT = MarkerManager.getMarker("EntityType");
   @Unique
   private boolean embPlus$checked = false;
   @Unique
   private boolean embPlus$whitelisted = false;

   @Unique
   @Override
   public boolean embPlus$isAllowed() {
      if (this.embPlus$checked) {
         return this.embPlus$whitelisted;
      } else {
         ResourceLocation resource = this.embPlus$resourceLocation();
         this.embPlus$whitelisted = EmbyTools.isWhitelisted(resource, EmbyConfig.entityWhitelist);
         this.embPlus$checked = true;
         SodiumExtras.LOGGER.debug(e$IT, "Whitelist checked for {}", resource.toString());
         return this.embPlus$whitelisted;
      }
   }

   @Unique
   public ResourceLocation embPlus$resourceLocation() {
      return BuiltInRegistries.ENTITY_TYPE.getKey(this.embPlus$cast());
   }

   @Unique
   private EntityType<?> embPlus$cast() {
      return (EntityType<?>)(Object)this;
   }
}
