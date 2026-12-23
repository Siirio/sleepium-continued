package dev.lull.opt;

import dev.lull.optsupport.TexturePrebuild;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A texture's picture decoded by a worker at the reload (TexturePrebuild) is taken instead of decoding on the render thread. */
@Mixin(SimpleTexture.class)
public abstract class TexturePrebuildImageMixin {
    @Shadow
    protected ResourceLocation location;

    @Inject(method = "getTextureImage", at = @At("HEAD"), cancellable = true)
    private void sleep$ready(ResourceManager resources, CallbackInfoReturnable<SimpleTexture.TextureImage> cir) {
        if (((Object) this).getClass() != SimpleTexture.class) return;   // a subclass makes its own picture
        SimpleTexture.TextureImage image = TexturePrebuild.take(location);
        if (image != null) cir.setReturnValue(image);
        else TexturePrebuild.learn(location);
    }
}
