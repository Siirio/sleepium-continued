package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.client.render.entity.The_Leviathan_Renderer;
import com.github.L_Ender.cataclysm.client.render.entity.Tidal_Tentacle_Renderer;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {The_Leviathan_Renderer.class, Tidal_Tentacle_Renderer.class},
   remap = false
)
public abstract class MixinCataclysmTentacleLight {
   @Unique
   private static final int sleepc$SIZE = 16;
   @Unique
   private static final int[] sleepc$xs = new int[16];
   @Unique
   private static final int[] sleepc$ys = new int[16];
   @Unique
   private static final int[] sleepc$zs = new int[16];
   @Unique
   private static final int[] sleepc$lights = new int[16];
   @Unique
   private static int sleepc$count;
   @Unique
   private static int sleepc$next;
   @Unique
   private static Level sleepc$level;

   @Shadow(
      remap = false
   )
   private int getLightColor(Entity head, Vec3 pos) {
      throw new AssertionError();
   }

   @Inject(
      method = {"render"},
      at = {@At("HEAD")},
      require = 0
   )
   private void sleepc$clearLightMemo(CallbackInfo ci) {
      sleepc$count = 0;
      sleepc$next = 0;
      sleepc$level = null;
   }

   @Redirect(
      method = {"render"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/github/L_Ender/cataclysm/client/render/entity/The_Leviathan_Renderer;getLightColor(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)I"
      ),
      require = 0
   )
   private int sleepc$leviathanLight(The_Leviathan_Renderer self, Entity head, Vec3 pos) {
      return this.sleepc$light(head, pos);
   }

   @Redirect(
      method = {"render"},
      at = @At(
         value = "INVOKE",
         target = "Lcom/github/L_Ender/cataclysm/client/render/entity/Tidal_Tentacle_Renderer;getLightColor(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;)I"
      ),
      require = 0
   )
   private int sleepc$tentacleLight(Tidal_Tentacle_Renderer self, Entity head, Vec3 pos) {
      return this.sleepc$light(head, pos);
   }

   @Unique
   private int sleepc$light(Entity head, Vec3 pos) {
      if (!CompatConfig.cataclysmCacheTentacleLight) {
         return this.getLightColor(head, pos);
      } else {
         int x = Mth.floor(pos.x);
         int y = Mth.floor(pos.y);
         int z = Mth.floor(pos.z);
         Level level = head.level();
         if (level != sleepc$level) {
            sleepc$level = level;
            sleepc$count = 0;
            sleepc$next = 0;
         }

         int[] xs = sleepc$xs;
         int[] ys = sleepc$ys;
         int[] zs = sleepc$zs;
         int i = 0;

         for (int n = sleepc$count; i < n; i++) {
            if (xs[i] == x && ys[i] == y && zs[i] == z) {
               return sleepc$lights[i];
            }
         }

         i = this.getLightColor(head, pos);
         int slot = sleepc$next;
         xs[slot] = x;
         ys[slot] = y;
         zs[slot] = z;
         sleepc$lights[slot] = i;
         sleepc$next = (slot + 1) % 16;
         if (sleepc$count < 16) {
            sleepc$count++;
         }

         return i;
      }
   }
}
