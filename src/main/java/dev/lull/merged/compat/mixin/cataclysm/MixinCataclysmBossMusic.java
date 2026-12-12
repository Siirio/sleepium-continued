package dev.lull.merged.compat.mixin.cataclysm;

import com.github.L_Ender.cataclysm.entity.etc.Animation_Monsters;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.lull.merged.compat.CompatConfig;
import net.minecraftforge.network.PacketDistributor.PacketTarget;
import net.minecraftforge.network.simple.SimpleChannel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(
   value = {Animation_Monsters.class},
   remap = false
)
public abstract class MixinCataclysmBossMusic {
   @Unique
   private boolean sleepc$stopSent;

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/network/simple/SimpleChannel;send(Lnet/minecraftforge/network/PacketDistributor$PacketTarget;Ljava/lang/Object;)V",
         ordinal = 0
      )},
      require = 0
   )
   private void sleepc$playMusic(SimpleChannel channel, PacketTarget target, Object message, Operation<Void> original) {
      this.sleepc$stopSent = false;
      original.call(new Object[]{channel, target, message});
   }

   @WrapOperation(
      method = {"m_8119_"},
      at = {@At(
         value = "INVOKE",
         target = "Lnet/minecraftforge/network/simple/SimpleChannel;send(Lnet/minecraftforge/network/PacketDistributor$PacketTarget;Ljava/lang/Object;)V",
         ordinal = 1
      )},
      require = 0
   )
   private void sleepc$stopMusicOnce(SimpleChannel channel, PacketTarget target, Object message, Operation<Void> original) {
      if (!CompatConfig.cataclysmBossMusicOnChange || !this.sleepc$stopSent) {
         this.sleepc$stopSent = true;
         original.call(new Object[]{channel, target, message});
      }
   }
}
