package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

/**
 * FusionQuadKeyHash (-Dlab.opt.FusionQuadKeyHashMixin): Fusion looks each connected quad's connections up by a record
 * key that lives as long as the quad's processor, and its hash walks the predicate every time (a block set's or map's
 * hashCode sums all its entries). The record's own hash, computed once per key. equals is untouched, so a predicate
 * whose hash changed could only cost a recomputation of the same connections.
 */
@Pseudo
@Mixin(targets = "com.supermartijn642.fusion.texture.types.connecting.ConnectingTextureType$QuadPredicatesKey", remap = false)
public abstract class FusionQuadKeyHashMixin {
    @Unique
    private int sleep$hash;   // 0: not computed (a race writes the same int twice)

    @WrapMethod(method = "hashCode")
    private int sleep$once(Operation<Integer> original) {
        int hash = this.sleep$hash;
        if (hash == 0) this.sleep$hash = hash = original.call();
        return hash;
    }
}
