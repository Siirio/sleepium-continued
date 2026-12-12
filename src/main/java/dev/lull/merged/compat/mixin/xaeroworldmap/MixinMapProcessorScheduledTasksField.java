package dev.lull.merged.compat.mixin.xaeroworldmap;

import dev.lull.merged.compat.CompatConfig;
import java.lang.reflect.Field;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import xaero.map.MapProcessor;

@Mixin(
   value = {MapProcessor.class},
   remap = false
)
public abstract class MixinMapProcessorScheduledTasksField {
   @Unique
   private boolean sleepc$scheduledTasksOpened;

   @Redirect(
      method = {"getMinecraftScheduledTasks"},
      at = @At(
         value = "INVOKE",
         target = "Ljava/lang/reflect/Field;setAccessible(Z)V"
      ),
      require = 0
   )
   private void sleepc$openOnce(Field field, boolean flag) {
      if (!CompatConfig.xaeroworldmapOpenReflectedFields) {
         field.setAccessible(flag);
      } else {
         if (!this.sleepc$scheduledTasksOpened) {
            field.setAccessible(true);
            this.sleepc$scheduledTasksOpened = true;
         }
      }
   }
}
