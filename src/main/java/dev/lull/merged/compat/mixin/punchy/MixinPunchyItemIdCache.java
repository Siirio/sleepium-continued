package dev.lull.merged.compat.mixin.punchy;

import dev.lull.merged.compat.CompatConfig;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import punchy.client.render.ToolTuning;

@Mixin(
   value = {ToolTuning.class},
   remap = false
)
public abstract class MixinPunchyItemIdCache {
   @Unique
   private static final ConcurrentHashMap<Item, ResourceLocation> sleepc$itemIds = new ConcurrentHashMap<>();

   @Redirect(
      method = {"idFor"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/core/DefaultedRegistry;getKey(Ljava/lang/Object;)Lnet/minecraft/resources/ResourceLocation;",
         remap = true
      ),
      require = 0
   )
   private static ResourceLocation sleepc$cachedItemId(DefaultedRegistry registry, Object value) {
      if (CompatConfig.punchyCacheItemIds && value instanceof Item item) {
         ResourceLocation id = sleepc$itemIds.get(item);
         if (id == null) {
            id = registry.getKey(item);
            if (id != null) {
               sleepc$itemIds.put(item, id);
            }
         }

         return id;
      } else {
         return registry.getKey(value);
      }
   }
}
