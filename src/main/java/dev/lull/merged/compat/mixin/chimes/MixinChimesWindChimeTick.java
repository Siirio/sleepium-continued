package dev.lull.merged.compat.mixin.chimes;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.core.ChimesPhantomScan;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(
   targets = {"com.cicada.chimes.block.entity.WindChimeBE"},
   remap = false
)
public abstract class MixinChimesWindChimeTick {
   @WrapOperation(
      method = {"tick"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/Level;m_45976_(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
      )},
      require = 0
   )
   private <T extends Entity> List<T> sleepc$phantomScan(Level level, Class<T> type, AABB box, Operation<List<T>> original) {
      return ChimesPhantomScan.skip(level, ((BlockEntity)(Object)this).getBlockPos()) ? Collections.emptyList() : (List)original.call(new Object[]{level, type, box});
   }
}
