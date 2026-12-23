package dev.lull.nat.zlib.mixin;

import dev.lull.nat.Zlib;
import java.io.InputStream;
import java.io.OutputStream;
import net.minecraft.world.level.chunk.storage.RegionFileVersion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chunk, entity and POI records of the zlib kind (what vanilla writes) go through the Rust zlib: every reader and
 * writer of a region file asks RegionFileVersion for its stream, so vanilla, ChunkIo and other mods' storage
 * threads all get it. GZip and uncompressed records keep vanilla's streams.
 */
@Mixin(RegionFileVersion.class)
public abstract class RegionZlibMixin {
    @Shadow @Final public static RegionFileVersion VERSION_DEFLATE;

    @Inject(method = "wrap(Ljava/io/OutputStream;)Ljava/io/OutputStream;", at = @At("HEAD"), cancellable = true)
    private void sleep$nativeDeflate(OutputStream target, CallbackInfoReturnable<OutputStream> callback) {
        if ((Object) this == VERSION_DEFLATE) callback.setReturnValue(Zlib.deflating(target));
    }

    @Inject(method = "wrap(Ljava/io/InputStream;)Ljava/io/InputStream;", at = @At("HEAD"), cancellable = true)
    private void sleep$nativeInflate(InputStream source, CallbackInfoReturnable<InputStream> callback) {
        if ((Object) this == VERSION_DEFLATE) callback.setReturnValue(Zlib.inflating(source));
    }
}
