package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.optsupport.ZipListing;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Zip resource and data packs are listed from an index of their folders (ZipListing) instead of a walk over the whole zip
 * for every listing: faster loading and reloading with large packs, the same files in the same order.
 */
@Mixin(FilePackResources.class)
public abstract class PackIndexMixin {
    @WrapOperation(method = "listResources", at = @At(value = "INVOKE", target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;", remap = false))
    private Enumeration<? extends ZipEntry> sleep$listed(ZipFile zip, Operation<Enumeration<? extends ZipEntry>> original,
                                                         PackType type, String namespace, String path, PackResources.ResourceOutput output) {
        return ZipListing.of(zip, () -> original.call(zip)).under(type.getDirectory() + "/" + namespace + "/" + path + "/");
    }

    @WrapOperation(method = "getNamespaces", at = @At(value = "INVOKE", target = "Ljava/util/zip/ZipFile;entries()Ljava/util/Enumeration;", remap = false))
    private Enumeration<? extends ZipEntry> sleep$namespaces(ZipFile zip, Operation<Enumeration<? extends ZipEntry>> original) {
        return ZipListing.of(zip, () -> original.call(zip)).namespaceHeads();
    }
}
