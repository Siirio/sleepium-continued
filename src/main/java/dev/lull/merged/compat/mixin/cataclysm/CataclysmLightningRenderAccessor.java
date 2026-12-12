package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.client.render.etc.LightningRender;
import java.util.Map;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(
   value = {LightningRender.class},
   remap = false
)
public interface CataclysmLightningRenderAccessor {
   @Accessor("boltOwners")
   Map<Object, ?> sleepc$boltOwners();
}
