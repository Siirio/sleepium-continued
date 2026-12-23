package dev.lull.startup.mixin;

import dev.lull.startup.ChannelIdWarmup;
import net.minecraft.server.Bootstrap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Netty's channel ids made ready in the background while the game starts (ChannelIdWarmup). */
@Mixin(Bootstrap.class)
public abstract class ChannelIdWarmupMixin {
    @Inject(method = "bootStrap", at = @At("HEAD"))
    private static void sleep$warmChannelIds(CallbackInfo ci) {
        ChannelIdWarmup.start();
    }
}
