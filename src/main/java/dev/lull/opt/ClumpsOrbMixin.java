package dev.lull.opt;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Experience orbs lying close together join into one, whatever their size, and are picked up without the pause between
 * orbs. The experience and mending are the same; there are fewer orbs and fewer pickup sounds.
 *
 * A joined orb is a plain vanilla orb whose value is the sum and whose count is 1, so saving, networking, Forge's pickup
 * event and mods that take orbs see all of its experience. Orbs join only up to 32767, the most vanilla can save.
 */
@Mixin(ExperienceOrb.class)
public abstract class ClumpsOrbMixin {
    @Unique private static final long SLEEP$MOST = Short.MAX_VALUE;

    @Shadow private int value;
    @Shadow private int count;
    @Shadow private int age;

    @Unique
    private static long sleep$total(ExperienceOrb orb) {
        ClumpsOrbMixin o = (ClumpsOrbMixin) (Object) orb;
        return (long) o.value * o.count;
    }

    @Inject(method = "tryMergeToExisting", at = @At("HEAD"), cancellable = true)
    private static void sleep$joinNew(ServerLevel level, Vec3 pos, int amount, CallbackInfoReturnable<Boolean> cir) {
        List<ExperienceOrb> near = level.getEntities(EntityTypeTest.forClass(ExperienceOrb.class), AABB.ofSize(pos, 1.0, 1.0, 1.0),
                orb -> !orb.isRemoved() && sleep$total(orb) + amount <= SLEEP$MOST);
        if (near.isEmpty()) {
            cir.setReturnValue(false);
            return;
        }
        ClumpsOrbMixin orb = (ClumpsOrbMixin) (Object) near.get(0);
        orb.value = (int) (sleep$total(near.get(0)) + amount);
        orb.count = 1;
        orb.age = 0;
        cir.setReturnValue(true);
    }

    @Inject(method = "canMerge(Lnet/minecraft/world/entity/ExperienceOrb;)Z", at = @At("HEAD"), cancellable = true)
    private void sleep$canJoin(ExperienceOrb other, CallbackInfoReturnable<Boolean> cir) {
        ExperienceOrb self = (ExperienceOrb) (Object) this;
        cir.setReturnValue(other != self && !other.isRemoved() && sleep$total(self) + sleep$total(other) <= SLEEP$MOST);
    }

    @Inject(method = "merge", at = @At("HEAD"), cancellable = true)
    private void sleep$join(ExperienceOrb other, CallbackInfo ci) {
        ci.cancel();
        long sum = sleep$total((ExperienceOrb) (Object) this) + sleep$total(other);
        // the sizes were checked before the whole list was walked; several orbs joined in one walk can pass the limit
        if (sum > SLEEP$MOST || other.isRemoved()) return;
        value = (int) sum;
        count = 1;
        age = Math.min(age, ((ClumpsOrbMixin) (Object) other).age);
        other.discard();
    }

    @ModifyConstant(method = "playerTouch", constant = @Constant(intValue = 2))
    private int sleep$noPause(int delay) {
        return 0;
    }

    /** vanilla measures the repair by the orb's whole value also for what is left after the first item */
    @ModifyExpressionValue(method = "repairPlayerItems", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/ExperienceOrb;value:I"))
    private int sleep$left(int orbValue, @Local(argsOnly = true) int amount) {
        return Math.min(orbValue, amount);
    }
}
