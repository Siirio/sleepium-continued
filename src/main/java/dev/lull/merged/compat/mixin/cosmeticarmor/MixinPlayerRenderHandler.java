package dev.lull.merged.compat.mixin.cosmeticarmor;

import com.google.common.cache.LoadingCache;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CosArmorRestoreQueueHolder;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(
   targets = {"lain.mods.cos.impl.client.PlayerRenderHandler"},
   remap = false
)
public abstract class MixinPlayerRenderHandler {
   @Redirect(
      method = {"handlePreRenderPlayer_High", "handlePostRenderPlayer_Low", "handlePreRenderPlayer_LowestCanceled", "handleRenderHand_High", "handleRenderHand_LowestCanceled", "handleRenderArm_High", "handleRenderArm_LowestCanceled"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/google/common/cache/LoadingCache;getUnchecked(Ljava/lang/Object;)Ljava/lang/Object;"
      ),
      require = 0
   )
   private Object sleepc$perPlayerRestoreQueue(LoadingCache<Object, Object> cache, Object key) {
      return CompatConfig.cosmeticarmorPerPlayerRestoreQueue && key instanceof Player && key instanceof CosArmorRestoreQueueHolder holder
         ? holder.sleepc$cosArmorRestoreQueue()
         : cache.getUnchecked(key);
   }
}
