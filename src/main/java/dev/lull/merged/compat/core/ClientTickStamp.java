package dev.lull.merged.compat.core;

import dev.lull.merged.compat.CompatConfig;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class ClientTickStamp {
   private static int stamp;

   private ClientTickStamp() {
   }

   public static void register() {
      if (FMLEnvironment.dist == Dist.CLIENT) {
         MinecraftForge.EVENT_BUS.addListener(ClientTickStamp::onClientTick);
      }
   }

   private static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         stamp++;
         if ((stamp & 127) == 0 && CompatConfig.geckolibShareAnimationData) {
            GeckoShare.trim();
         }
      }
   }

   public static int current() {
      return stamp;
   }

   public static int currentOnRenderThread() {
      return Minecraft.getInstance().isSameThread() ? stamp : -1;
   }
}
