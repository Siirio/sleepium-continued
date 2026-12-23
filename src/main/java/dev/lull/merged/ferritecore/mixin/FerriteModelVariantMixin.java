package dev.lull.merged.ferritecore.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A model location's variant ("facing=north,half=top") is built anew for every state of every block; every constructor
 * passes it through lowercaseVariant. Namespace and path are already the source location's own strings in 1.20.1.
 */
@Mixin(ModelResourceLocation.class)
public abstract class FerriteModelVariantMixin {
    @ModifyReturnValue(method = "lowercaseVariant", at = @At("RETURN"))
    private static String sleep$share(String variant) {
        return variant.intern();
    }
}
