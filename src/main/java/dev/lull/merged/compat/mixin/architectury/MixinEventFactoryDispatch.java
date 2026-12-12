package dev.lull.merged.compat.mixin.architectury;

import dev.lull.merged.compat.CompatConfig;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(
   targets = {"dev.architectury.event.EventFactory"},
   remap = false
)
public abstract class MixinEventFactoryDispatch {
   @Overwrite(
      remap = false
   )
   private static <T, R> R invokeMethod(T listener, Method method, Object[] args) throws Throwable {
      if (!CompatConfig.architecturyDirectEventDispatch) {
         return (R)MethodHandles.lookup().unreflect(method).bindTo(listener).invokeWithArguments(args);
      } else {
         try {
            return (R)method.invoke(listener, args);
         } catch (InvocationTargetException var4) {
            throw var4.getCause();
         }
      }
   }
}
