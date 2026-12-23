package dev.lull.startup.mixin;

import com.google.gson.JsonElement;
import dev.lull.startup.StartupMarks;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The time of RecipeManager.apply (every mod's recipe serializer turns its JSON into recipes here), logged with the
 * number of recipe files it was given. A recipe cache is built only if this line shows more than a second. Log only.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeMarksMixin {
    @Unique private long sleep$began;

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("HEAD"))
    private void sleep$begin(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        sleep$began = System.nanoTime();
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            at = @At("RETURN"))
    private void sleep$end(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler, CallbackInfo ci) {
        StartupMarks.line("RecipeManager.apply: " + files.size() + " recipe files, " + (System.nanoTime() - sleep$began) / 1_000_000L + " ms");
    }
}
