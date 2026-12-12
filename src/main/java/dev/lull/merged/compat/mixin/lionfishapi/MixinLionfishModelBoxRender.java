package dev.lull.merged.compat.mixin.lionfishapi;

import com.github.L_Ender.lionfishapi.client.model.tools.AdvancedModelBox;
import dev.lull.merged.compat.CompatConfig;
import dev.lull.merged.compat.core.CitadelModelVertices;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.objects.ObjectList;
import net.caffeinemc.mods.sodium.api.vertex.buffer.VertexBufferWriter;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {AdvancedModelBox.class},
   remap = false
)
public abstract class MixinLionfishModelBoxRender {
   @Unique
   private static final Quaternionf sleepc$rotation = new Quaternionf();
   @Shadow
   public ObjectList<?> cubeList;
   @Unique
   private CitadelModelVertices sleepc$vertices;

   @Shadow
   private void doRender(Pose pose, VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha) {
      throw new AssertionError();
   }

   @Inject(
      method = {"doRender"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$renderThroughWriter(
      Pose pose, VertexConsumer consumer, int light, int overlay, float red, float green, float blue, float alpha, CallbackInfo ci
   ) {
      if (CompatConfig.lionfishapiFastModelRender) {
         VertexBufferWriter writer = VertexBufferWriter.tryOf(consumer);
         if (writer != null) {
            CitadelModelVertices vertices = this.sleepc$vertices;
            if (vertices == null || !vertices.matches(this.cubeList)) {
               try {
                  vertices = CitadelModelVertices.capture(
                     this.cubeList, (identity, recorder) -> this.doRender(identity, recorder, 0, 0, 1.0F, 1.0F, 1.0F, 1.0F)
                  );
               } catch (RuntimeException var13) {
                  vertices = CitadelModelVertices.empty(this.cubeList);
               }

               this.sleepc$vertices = vertices;
            }

            if (vertices.isDrawable()) {
               vertices.emit(pose, writer, light, overlay, red, green, blue, alpha);
               ci.cancel();
            }
         }
      }
   }

   @Redirect(
      method = {"translateAndRotate"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/mojang/math/Axis;m_252961_(F)Lorg/joml/Quaternionf;"
      ),
      require = 0
   )
   private Quaternionf sleepc$reuseRotation(Axis axis, float angle) {
      if (CompatConfig.lionfishapiReuseBoxRotations) {
         if (axis == Axis.ZP) {
            return sleepc$rotation.rotationZ(angle);
         }

         if (axis == Axis.YP) {
            return sleepc$rotation.rotationY(angle);
         }

         if (axis == Axis.XP) {
            return sleepc$rotation.rotationX(angle);
         }
      }

      return axis.rotation(angle);
   }
}
