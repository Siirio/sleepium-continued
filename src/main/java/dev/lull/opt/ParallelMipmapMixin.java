package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The smaller copies of block and item textures (mipmaps) are made on several threads instead of one while resources
 * load: faster loading and reloading, the same textures (each sprite is worked on by one thread).
 */
@Mixin(SpriteLoader.class)
public abstract class ParallelMipmapMixin {
    @WrapOperation(method = "lambda$stitch$2(Ljava/util/Map;I)V", at = @At(value = "INVOKE", target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V", remap = false))
    private static void sleep$parallel(Collection<TextureAtlasSprite> sprites, Consumer<TextureAtlasSprite> each, Operation<Void> original) {
        sprites.parallelStream().forEach(each);
    }
}
