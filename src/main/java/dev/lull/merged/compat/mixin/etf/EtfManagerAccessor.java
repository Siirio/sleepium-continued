package dev.lull.merged.compat.mixin.etf;

import java.util.HashMap;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import traben.entity_texture_features.features.ETFManager;
import traben.entity_texture_features.features.texture_handlers.ETFTextureVariator;

@Mixin(
   value = {ETFManager.class},
   remap = false
)
public interface EtfManagerAccessor {
   @Accessor("VARIATOR_MAP")
   HashMap<ResourceLocation, ETFTextureVariator> sleepc$variators();
}
