package me.jellysquid.mods.sodium.mixin.extras.entitydistance;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.embeddedt.embeddium.extras.EmbyConfig;
import org.embeddedt.embeddium.extras.EmbyTools;
import org.embeddedt.embeddium.extras.SodiumExtras;
import org.embeddedt.embeddium.extras.foundation.entitydistance.IWhitelistCheck;

@Mixin({BlockEntityType.class})
public abstract class TileEntityTypeMixin implements IWhitelistCheck {
   @Unique
   private static final Marker e$IT = MarkerManager.getMarker("BlockEntityType");
   @Unique
   private boolean embPlus$checked = false;
   @Unique
   private boolean embPlus$whitelisted = false;

   @Override
   public boolean embPlus$isAllowed() {
      if (this.embPlus$checked) {
         return this.embPlus$whitelisted;
      } else {
         ResourceLocation resource = getKey(this.embPlus$cast());
         this.embPlus$whitelisted = EmbyTools.isWhitelisted(resource, EmbyConfig.tileEntityWhitelist);
         this.embPlus$checked = true;
         SodiumExtras.LOGGER.debug(e$IT, "Whitelist checked for {}", resource.toString());
         return this.embPlus$whitelisted;
      }
   }

   @Shadow
   public static ResourceLocation getKey(BlockEntityType<?> pBlockEntityType) {
      throw new UnsupportedOperationException("stub!");
   }

   @Unique
   private BlockEntityType<?> embPlus$cast() {
      return (BlockEntityType<?>)(Object)this;
   }
}
