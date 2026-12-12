package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Part of WhitecapColumnMemoMixin: the frame step whose length the memory lasts (TileStore.onFrame). */
@Pseudo
@Mixin(targets = "dev.fallingcloud.whitecap.render.TileStore", remap = false)
public abstract class WhitecapColumnMemoFrameMixin {
    @Inject(method = "onFrame", at = @At("HEAD"))
    private void sleep$begin(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.world.phys.Vec3 camera, double lookX, double lookZ, CallbackInfo ci) {
        dev.lull.optsupport.WhitecapColumnMemo.begin();
    }

    @Inject(method = "onFrame", at = @At("RETURN"))
    private void sleep$end(net.minecraft.client.multiplayer.ClientLevel level, net.minecraft.world.phys.Vec3 camera, double lookX, double lookZ, CallbackInfo ci) {
        dev.lull.optsupport.WhitecapColumnMemo.end();
    }
}
