package dev.lull.merged.compat.core;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.objects.ObjectList;
import java.util.function.BiConsumer;
import net.caffeinemc.mods.sodium.api.math.MatrixHelper;
import net.caffeinemc.mods.sodium.api.util.ColorABGR;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import net.caffeinemc.mods.sodium.api.vertex.format.common.ModelVertex;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;

public final class CitadelModelVertices {
   private static final int FLOATS_PER_VERTEX = 8;
   private static final int VERTICES_PER_PUSH = 64;
   static final Pose IDENTITY = new PoseStack().last();
   private final float[] vertices;
   private final int vertexCount;
   private final int boxCount;
   private final Object lastBox;

   private CitadelModelVertices(float[] vertices, int boxCount, Object lastBox) {
      this.vertices = vertices;
      this.vertexCount = vertices.length / 8;
      this.boxCount = boxCount;
      this.lastBox = lastBox;
   }

   public boolean matches(ObjectList<?> boxes) {
      int size = boxes.size();
      return size == this.boxCount && (size == 0 || boxes.get(size - 1) == this.lastBox);
   }

   public static CitadelModelVertices capture(ObjectList<?> boxes, BiConsumer<Pose, VertexConsumer> renderer) {
      CitadelModelVertices.Recorder recorder = new CitadelModelVertices.Recorder();
      renderer.accept(IDENTITY, recorder);
      int size = boxes.size();
      return new CitadelModelVertices(recorder.data.toFloatArray(), size, size == 0 ? null : boxes.get(size - 1));
   }

   public static CitadelModelVertices empty(ObjectList<?> boxes) {
      int size = boxes.size();
      return new CitadelModelVertices(new float[0], size, size == 0 ? null : boxes.get(size - 1));
   }

   public boolean isDrawable() {
      return this.vertexCount > 0 && (this.vertexCount & 3) == 0;
   }

   public void emit(Pose pose, VertexBufferWriter writer, int light, int overlay, float red, float green, float blue, float alpha) {
      Matrix4f position = pose.pose();
      Matrix3f normalMatrix = pose.normal();
      int color = ColorABGR.pack(red, green, blue, alpha);
      float[] data = this.vertices;
      int total = this.vertexCount;
      MemoryStack stack = MemoryStack.stackPush();

      try {
         long buffer = stack.nmalloc(64, 2304);
         int vertex = 0;

         while (vertex < total) {
            int batch = Math.min(64, total - vertex);
            long ptr = buffer;
            int normal = 0;

            for (int i = 0; i < batch; vertex++) {
               int base = vertex * 8;
               float x = data[base];
               float y = data[base + 1];
               float z = data[base + 2];
               if ((vertex & 3) == 0) {
                  normal = MatrixHelper.transformNormal(normalMatrix, data[base + 5], data[base + 6], data[base + 7]);
               }

               ModelVertex.write(
                  ptr,
                  MatrixHelper.transformPositionX(position, x, y, z),
                  MatrixHelper.transformPositionY(position, x, y, z),
                  MatrixHelper.transformPositionZ(position, x, y, z),
                  color,
                  data[base + 3],
                  data[base + 4],
                  overlay,
                  light,
                  normal
               );
               ptr += 36L;
               i++;
            }

            MemoryStack frame = stack.push();

            try {
               writer.push(frame, buffer, batch, ModelVertex.FORMAT);
            } catch (Throwable var29) {
               if (frame != null) {
                  try {
                     frame.close();
                  } catch (Throwable var28) {
                     var29.addSuppressed(var28);
                  }
               }

               throw var29;
            }

            if (frame != null) {
               frame.close();
            }
         }
      } catch (Throwable var30) {
         if (stack != null) {
            try {
               stack.close();
            } catch (Throwable var27) {
               var30.addSuppressed(var27);
            }
         }

         throw var30;
      }

      if (stack != null) {
         stack.close();
      }
   }

   static final class Recorder implements VertexConsumer {
      final FloatArrayList data = new FloatArrayList();

      public void vertex(
         float x,
         float y,
         float z,
         float red,
         float green,
         float blue,
         float alpha,
         float u,
         float v,
         int overlay,
         int light,
         float normalX,
         float normalY,
         float normalZ
      ) {
         this.data.add(x);
         this.data.add(y);
         this.data.add(z);
         this.data.add(u);
         this.data.add(v);
         this.data.add(normalX);
         this.data.add(normalY);
         this.data.add(normalZ);
      }

      public VertexConsumer vertex(double x, double y, double z) {
         throw new UnsupportedOperationException();
      }

      public VertexConsumer color(int red, int green, int blue, int alpha) {
         throw new UnsupportedOperationException();
      }

      public VertexConsumer uv(float u, float v) {
         throw new UnsupportedOperationException();
      }

      public VertexConsumer overlayCoords(int u, int v) {
         throw new UnsupportedOperationException();
      }

      public VertexConsumer uv2(int u, int v) {
         throw new UnsupportedOperationException();
      }

      public VertexConsumer normal(float x, float y, float z) {
         throw new UnsupportedOperationException();
      }

      public void endVertex() {
         throw new UnsupportedOperationException();
      }

      public void defaultColor(int red, int green, int blue, int alpha) {
      }

      public void unsetDefaultColor() {
      }
   }
}
