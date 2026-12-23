package dev.lull.startup.mixin;

import dev.lull.startup.BakeMarks;
import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.ForgeHooksClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The two model events Forge posts to every mod while the models are baked: the time each took, and (BakeMarks) what
 * the diagonal-block handler of PuzzlesLib's loop cost inside the first. Log only; the posts themselves (and
 * ModernFix's redirect of them) are not touched.
 */
@Mixin(value = ForgeHooksClient.class, remap = false)
public abstract class BakeMarksMixin {
    @Inject(method = "onModifyBakingResult", at = @At("HEAD"))
    private static void sleep$resultBegins(Map<ResourceLocation, BakedModel> models, ModelBakery bakery, CallbackInfo ci) {
        BakeMarks.begin("ModifyBakingResult");
    }

    @Inject(method = "onModifyBakingResult", at = @At("RETURN"))
    private static void sleep$resultEnds(Map<ResourceLocation, BakedModel> models, ModelBakery bakery, CallbackInfo ci) {
        BakeMarks.end("ModifyBakingResult");
        BakeMarks.reportHandlers();
    }

    @Inject(method = "onModelBake", at = @At("HEAD"))
    private static void sleep$bakedBegins(ModelManager manager, Map<ResourceLocation, BakedModel> models, ModelBakery bakery, CallbackInfo ci) {
        BakeMarks.begin("BakingCompleted");
    }

    @Inject(method = "onModelBake", at = @At("RETURN"))
    private static void sleep$bakedEnds(ModelManager manager, Map<ResourceLocation, BakedModel> models, ModelBakery bakery, CallbackInfo ci) {
        BakeMarks.end("BakingCompleted");
    }
}
