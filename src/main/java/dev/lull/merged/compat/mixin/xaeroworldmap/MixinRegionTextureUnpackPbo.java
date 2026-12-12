package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL30;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xaero.map.graphics.PixelBuffers;
import xaero.map.region.texture.RegionTexture;

@Mixin(
   value = {RegionTexture.class},
   remap = false
)
public abstract class MixinRegionTextureUnpackPbo {
   @Unique
   private static final int sleepc$STREAM_MAP = 42;
   @Unique
   private static byte sleepc$mapRange;

   @Redirect(
      method = {"writeToUnpackPBO(ILxaero/map/pool/buffer/PoolTextureDirectBufferUnit;Z)V"},
      at = @At(
         value = "INVOKE",
         target = "Lxaero/map/graphics/PixelBuffers;glMapBuffer(II)Ljava/nio/ByteBuffer;"
      ),
      require = 0
   )
   private ByteBuffer sleepc$orphanBeforeMap(int target, int access) {
      if (!CompatConfig.xaeroworldmapOrphanUploadPbo) {
         return PixelBuffers.glMapBuffer(target, access);
      } else {
         PixelBuffers.glBufferData(target, 16384L, 35040);
         return access == 35001 && sleepc$canMapRange() ? GL30.glMapBufferRange(target, 0L, 16384L, 42) : PixelBuffers.glMapBuffer(target, access);
      }
   }

   @Unique
   private static boolean sleepc$canMapRange() {
      byte state = sleepc$mapRange;
      if (state == 0) {
         state = (byte)(GL.getCapabilities().OpenGL30 ? 1 : 2);
         sleepc$mapRange = state;
      }

      return state == 1;
   }
}
