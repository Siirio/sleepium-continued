package dev.lull.opt;

import dev.lull.merged.fastquit.SavingWorlds;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** FastQuitMinecraftMixin's end: the saved world is announced. */
@Mixin(MinecraftServer.class)
public abstract class FastQuitServerMixin {
    @Inject(method = "onServerExit", at = @At("RETURN"))
    private void sleep$saved(CallbackInfo ci) {
        if ((Object) this instanceof IntegratedServer server) SavingWorlds.finished(server);
    }
}
