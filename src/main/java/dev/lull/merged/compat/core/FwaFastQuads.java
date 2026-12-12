package dev.lull.merged.compat.core;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import me.jellysquid.mods.sodium.client.model.quad.ModelQuadView;
import me.jellysquid.mods.sodium.client.render.texture.SpriteUtil;
import me.jellysquid.mods.sodium.client.util.ModelQuadUtil;
import net.caffeinemc.mods.sodium.api.math.MatrixHelper;
import net.caffeinemc.mods.sodium.api.util.ColorABGR;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatDescription;
import net.caffeinemc.mods.sodium.api.vertex.format.VertexFormatRegistry;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class FwaFastQuads {
   public static volatile boolean enabled = true;
   public static volatile boolean cullBackFaces = true;
   public static long culled;
   public static long emitted;
   public static final int SOLID = 0;
   public static final int CUTOUT_MIPPED = 1;
   public static final int TRANSLUCENT = 2;
   private static final int STRIDE = 32;
   private static final long[] scratch = new long[3];
   private static final int[] capacity = new int[3];
   private static final int[] count = new int[3];
   private static VertexFormatDescription format;
   private static boolean shadersChecked;
   private static boolean shaders;
   private static final float[] POSITIONS = new float[12];
   private static final double BACK_MARGIN = 0.0225;

   private FwaFastQuads() {
   }

   public static boolean active() {
      if (!enabled) {
         return false;
      } else {
         if (!shadersChecked) {
            shaders = IrisState.shaderPackInUse();
            shadersChecked = true;
         }

         return !shaders;
      }
   }

   private static RenderType type(int slot) {
      return slot == 0 ? RenderType.solid() : (slot == 1 ? RenderType.cutoutMipped() : RenderType.translucentMovingBlock());
   }

   public static void emit(int slot, Pose pose, BakedQuad bakedQuad, float r, float g, float b, int light) {
      if (bakedQuad.getVertices().length >= 32) {
         int n = count[slot];
         if (n + 4 > capacity[slot]) {
            int grown = Math.max(256, capacity[slot] * 2);
            scratch[slot] = scratch[slot] == 0L ? MemoryUtil.nmemAlloc(grown * 32L) : MemoryUtil.nmemRealloc(scratch[slot], grown * 32L);
            capacity[slot] = grown;
         }

         ModelQuadView quad = (ModelQuadView)bakedQuad;
         Matrix4f position = pose.pose();
         Matrix3f normalMatrix = pose.normal();
         int tint = ColorABGR.pack(r, g, b, 1.0F);
         int face = MatrixHelper.transformNormal(normalMatrix, quad.getLightFace());
         float[] p = POSITIONS;

         for (int i = 0; i < 4; i++) {
            float x = quad.getX(i);
            float y = quad.getY(i);
            float z = quad.getZ(i);
            p[i * 3] = MatrixHelper.transformPositionX(position, x, y, z);
            p[i * 3 + 1] = MatrixHelper.transformPositionY(position, x, y, z);
            p[i * 3 + 2] = MatrixHelper.transformPositionZ(position, x, y, z);
         }

         if (cullBackFaces && slot != 2 && facesAway(p, 0, 3, 6) && facesAway(p, 6, 9, 0)) {
            culled++;
         } else {
            long ptr = scratch[slot] + n * 32L;

            for (int i = 0; i < 4; ptr += 32L) {
               int packed = quad.getForgeNormal(i);
               MemoryUtil.memPutFloat(ptr, p[i * 3]);
               MemoryUtil.memPutFloat(ptr + 4L, p[i * 3 + 1]);
               MemoryUtil.memPutFloat(ptr + 8L, p[i * 3 + 2]);
               MemoryUtil.memPutInt(ptr + 12L, ModelQuadUtil.mixARGBColors(quad.getColor(i), tint));
               MemoryUtil.memPutFloat(ptr + 16L, quad.getTexU(i));
               MemoryUtil.memPutFloat(ptr + 20L, quad.getTexV(i));
               MemoryUtil.memPutInt(ptr + 24L, ModelQuadUtil.mergeBakedLight(quad.getLight(i), light));
               MemoryUtil.memPutInt(ptr + 28L, (packed & 16777215) == 0 ? face : MatrixHelper.transformNormal(normalMatrix, packed));
               i++;
            }

            count[slot] = n + 4;
            emitted++;
            SpriteUtil.markSpriteActive(quad.getSprite());
         }
      }
   }

   private static boolean facesAway(float[] p, int a, int b, int c) {
      double ux = p[b] - p[a];
      double uy = p[b + 1] - p[a + 1];
      double uz = p[b + 2] - p[a + 2];
      double vx = p[c] - p[a];
      double vy = p[c + 1] - p[a + 1];
      double vz = p[c + 2] - p[a + 2];
      double nx = uy * vz - uz * vy;
      double ny = uz * vx - ux * vz;
      double nz = ux * vy - uy * vx;
      double dot = nx * p[a] + ny * p[a + 1] + nz * p[a + 2];
      if (dot <= 0.0) {
         return false;
      } else {
         double lenSq = nx * nx + ny * ny + nz * nz;
         return dot * dot > 0.0225 * lenSq;
      }
   }

   public static void newFrame() {
      shadersChecked = false;
   }

   public static void flush(MultiBufferSource source) {
      for (int slot = 0; slot < 3; slot++) {
         int n = count[slot];
         if (n != 0) {
            count[slot] = 0;
            if (source != null) {
               VertexConsumer consumer = source.getBuffer(type(slot));
               VertexBufferWriter writer = IrisState.shaderPackInUse() ? null : VertexBufferWriter.tryOf(consumer);
               if (writer != null) {
                  if (format == null) {
                     format = VertexFormatRegistry.instance().get(DefaultVertexFormat.BLOCK);
                  }

                  MemoryStack stack = MemoryStack.stackPush();

                  try {
                     writer.push(stack, scratch[slot], n, format);
                  } catch (Throwable var12) {
                     if (stack != null) {
                        try {
                           stack.close();
                        } catch (Throwable var11) {
                           var12.addSuppressed(var11);
                        }
                     }

                     throw var12;
                  }

                  if (stack != null) {
                     stack.close();
                  }
               } else {
                  long ptr = scratch[slot];

                  for (int i = 0; i < n; ptr += 32L) {
                     int color = MemoryUtil.memGetInt(ptr + 12L);
                     int light = MemoryUtil.memGetInt(ptr + 24L);
                     int normal = MemoryUtil.memGetInt(ptr + 28L);
                     consumer.vertex(
                        MemoryUtil.memGetFloat(ptr),
                        MemoryUtil.memGetFloat(ptr + 4L),
                        MemoryUtil.memGetFloat(ptr + 8L),
                        (color & 0xFF) / 255.0F,
                        (color >>> 8 & 0xFF) / 255.0F,
                        (color >>> 16 & 0xFF) / 255.0F,
                        (color >>> 24) / 255.0F,
                        MemoryUtil.memGetFloat(ptr + 16L),
                        MemoryUtil.memGetFloat(ptr + 20L),
                        0,
                        light,
                        (byte)normal / 127.0F,
                        (byte)(normal >> 8) / 127.0F,
                        (byte)(normal >> 16) / 127.0F
                     );
                     i++;
                  }
               }
            }
         }
      }
   }
}
