package dev.lull.opt;

import dev.lull.optsupport.PbrIndex;
import net.irisshaders.iris.texture.pbr.PBRType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Emberlens looks for the normal and specular picture of every sprite of every atlas, one pack walk each. The packs'
 * pictures are listed once (PbrIndex); a sprite with none returns at once, a sprite with one is loaded as before.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.texture.pbr.loader.AtlasPBRLoader", remap = false)
public abstract class IrisPbrIndexMixin {
    @Shadow
    protected abstract ResourceLocation getPBRImageLocation(ResourceLocation spriteName, PBRType pbrType);

    @Inject(method = "createPBRSprite", at = @At("HEAD"), cancellable = true)
    private void sleep$none(TextureAtlasSprite sprite, ResourceManager resources, TextureAtlas atlas, int atlasWidth, int atlasHeight,
            int mipLevel, PBRType pbrType, CallbackInfoReturnable<Object> cir) {
        if (!PbrIndex.may(resources, getPBRImageLocation(sprite.contents().name(), pbrType))) cir.setReturnValue(null);
    }
}
