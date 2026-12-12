package dev.lull.merged.compat.mixin.cataclysm;

import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin({ModelPart.class})
public interface CataclysmModelPartAccessor {
   @Accessor("children")
   Map<String, ModelPart> sleepc$children();
}
