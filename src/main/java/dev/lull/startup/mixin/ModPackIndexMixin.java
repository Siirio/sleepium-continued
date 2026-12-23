package dev.lull.startup.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.startup.ModPackIndex;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import net.minecraft.FileUtil;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraftforge.resource.PathPackResources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mod jars' resource packs answer lookups and listings from an index of the jar's folders (ModPackIndex). */
@Mixin(PathPackResources.class)
public abstract class ModPackIndexMixin {
    @Shadow(remap = false)
    protected abstract Path resolve(String... paths);

    @WrapOperation(method = "getRootResource", at = @At(value = "INVOKE",
            target = "Ljava/nio/file/Files;exists(Ljava/nio/file/Path;[Ljava/nio/file/LinkOption;)Z", remap = false))
    private boolean sleep$indexedExists(Path path, LinkOption[] options, Operation<Boolean> original) {
        return ModPackIndex.covers(path) ? ModPackIndex.exists(path) : original.call(path, options);
    }

    @Inject(method = "listResources", at = @At("HEAD"), cancellable = true)
    private void sleep$indexedList(PackType type, String namespace, String path, PackResources.ResourceOutput output, CallbackInfo ci) {
        Path folder = resolve(type.getDirectory(), namespace).toAbsolutePath();
        if (!ModPackIndex.covers(folder)) return;
        // an invalid path goes on to the game's own code, which reports it
        FileUtil.decomposePath(path).get().ifLeft(parts -> {
            ModPackIndex.list(namespace, folder, parts, output);
            ci.cancel();
        });
    }
}
