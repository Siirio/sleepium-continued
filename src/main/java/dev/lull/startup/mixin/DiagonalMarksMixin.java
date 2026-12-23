package dev.lull.startup.mixin;

import dev.lull.startup.BakeMarks;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DiagonalBlocks' model handler (jar inside DiagonalFences, DiagonalWalls and DiagonalWindows), which PuzzlesLib calls
 * once for every block state of the game: its calls, the models it made and the time inside it are counted and logged
 * after the model event. Nothing of its result or arguments is touched.
 */
@Pseudo
@Mixin(targets = "fuzs.diagonalblocks.client.handler.DiagonalModelHandler", remap = false)
public abstract class DiagonalMarksMixin {
    @Inject(method = "onModifyUnbakedModel", at = @At("HEAD"), require = 0)
    private static void sleep$enter(ResourceLocation location, Supplier<?> model, Function<?, ?> getter, BiConsumer<?, ?> adder,
            CallbackInfoReturnable<Object> cir) {
        BakeMarks.handlerEnter();
    }

    @Inject(method = "onModifyUnbakedModel", at = @At("RETURN"), require = 0)
    private static void sleep$exit(ResourceLocation location, Supplier<?> model, Function<?, ?> getter, BiConsumer<?, ?> adder,
            CallbackInfoReturnable<Object> cir) {
        BakeMarks.handlerExit(cir.getReturnValue());
    }
}
