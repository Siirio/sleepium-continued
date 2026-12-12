package dev.lull.merged.compat.mixin.alexsmobs;

import com.github.alexthe666.alexsmobs.event.ServerEvents;
import dev.lull.merged.compat.CompatConfig;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {ServerEvents.class},
   remap = false
)
public abstract class MixinAlexsMobsServerEvents {
   @Inject(
      method = {"onEntityFinalizeSpawn"},
      at = {@At("HEAD")},
      cancellable = true,
      require = 0
   )
   private void sleepc$skipCreeperAvoidGoals(FinalizeSpawn event, CallbackInfo ci) {
      if (CompatConfig.alexsmobsSkipCreeperAvoidGoals && event.getEntity() instanceof Creeper) {
         ci.cancel();
      }
   }

   @ModifyArg(
      method = {"onEntityFinalizeSpawn"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/entity/ai/goal/target/NearestAttackableTargetGoal;<init>(Lnet/minecraft/world/entity/Mob;Ljava/lang/Class;IZZLjava/util/function/Predicate;)V"
      ),
      index = 2,
      require = 0
   )
   private int sleepc$throttleSpiderFlyScan(int randomInterval) {
      if (randomInterval != 1) {
         return randomInterval;
      } else {
         int configured = CompatConfig.alexsmobsSpiderFlyScanInterval;
         return configured > 0 ? configured : randomInterval;
      }
   }
}
