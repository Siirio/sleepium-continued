package dev.lull.opt;

import dev.lull.optsupport.TrackFast;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * lab.opt.TrackFast: the tracker's per-pair check with the distance first (optsupport/TrackFast). Only the range lookup
 * is redirected, so vanilla's decision and other mods' changes to it (Asterion's cinematic boss) stay.
 */
@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public abstract class TrackFastMixin {
    @Shadow @Final Entity entity;
    @Shadow @Final private int range;

    @Shadow
    private int getEffectiveRange() {
        throw new AssertionError();
    }

    @Shadow
    private int scaledRange(int trackingDistance) {
        throw new AssertionError();
    }

    @Redirect(method = "updatePlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap$TrackedEntity;getEffectiveRange()I"))
    private int sleep$range(@Coerce Object self, ServerPlayer player) {
        if (!TrackFast.active) return this.getEffectiveRange();
        // the tracker's own ChunkMap (vanilla's ChunkMap.this): its entity's level's - not the synthetic this$0, which the
        // production (SRG) jar does not carry under that name (11-22: "@Shadow field this$0 was not located")
        int cap = ((TrackFastChunkMapAccessor) ((ServerLevel) this.entity.level()).getChunkSource().chunkMap).sleep$viewDistance() * 16;
        double dx = player.getX() - this.entity.getX(), dz = player.getZ() - this.entity.getZ();
        double d1 = dx * dx + dz * dz;
        int eff;
        if (d1 > (double) cap * cap) {   // beyond min(range, view * 16) whatever the range: any range up to the cap says no
            eff = 0;
            TrackFast.far++;
        } else {
            eff = TrackFast.noPassengers(this.entity, ((TrackFastEntityAccessor) this.entity).sleep$passengers()) ? this.scaledRange(this.range) : this.getEffectiveRange();
            TrackFast.near++;
        }
        if (TrackFast.VERIFY) {
            double real = Math.min(this.getEffectiveRange(), cap), ours = Math.min(eff, cap);
            TrackFast.CHECKED.increment();
            if (d1 <= real * real != d1 <= ours * ours) TrackFast.MISMATCH.increment();
            TrackFast.maybeReport();
        }
        return eff;
    }
}
