// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import dev.lull.merged.geofast.BonePlan;
import dev.lull.merged.geofast.PlanProvider;
import dev.lull.merged.geofast.SelectedBonePlan;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

/** Armour draws one slot: the plan names that slot's bones after GeckoLib has set their visibility. */
@Mixin(value = GeoArmorRenderer.class, remap = false)
public abstract class GeoFastArmorMixin implements PlanProvider {
    @Shadow protected GeoBone head;
    @Shadow protected GeoBone body;
    @Shadow protected GeoBone rightArm;
    @Shadow protected GeoBone leftArm;
    @Shadow protected GeoBone rightLeg;
    @Shadow protected GeoBone leftLeg;
    @Shadow protected GeoBone rightBoot;
    @Shadow protected GeoBone leftBoot;
    @Unique private final SelectedBonePlan sleep$plan = new SelectedBonePlan(true);

    @Override
    public BonePlan sleep$getBonePlan() {
        return sleep$plan;
    }

    @Inject(method = "applyBoneVisibilityBySlot", at = @At("TAIL"))
    private void sleep$slot(EquipmentSlot slot, CallbackInfo ci) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        sleep$plan.disable();
        switch (slot) {
            case HEAD -> sleep$include(head, model.head.visible);
            case CHEST -> {
                sleep$include(body, model.body.visible);
                sleep$include(rightArm, model.rightArm.visible);
                sleep$include(leftArm, model.leftArm.visible);
            }
            case LEGS -> {
                sleep$include(rightLeg, model.rightLeg.visible);
                sleep$include(leftLeg, model.leftLeg.visible);
            }
            case FEET -> {
                sleep$include(rightBoot, model.rightLeg.visible);
                sleep$include(leftBoot, model.leftLeg.visible);
            }
            default -> {}
        }
    }

    @Inject(method = "applyBoneVisibilityByPart", at = @At("TAIL"))
    private void sleep$part(EquipmentSlot slot, ModelPart part, HumanoidModel<?> model, CallbackInfo ci) {
        boolean feet = slot == EquipmentSlot.FEET;
        GeoBone bone = part == model.hat || part == model.head ? head
                : part == model.body ? body
                : part == model.leftArm ? leftArm
                : part == model.rightArm ? rightArm
                : part == model.leftLeg ? feet ? leftBoot : leftLeg
                : part == model.rightLeg ? feet ? rightBoot : rightLeg : null;
        if (bone == null) sleep$plan.disable();
        else sleep$plan.selectOnly(bone);
    }

    @Inject(method = "doPostRenderCleanup", at = @At("TAIL"))
    private void sleep$done(CallbackInfo ci) {
        sleep$plan.disable();
    }

    @Unique
    private void sleep$include(GeoBone bone, boolean visible) {
        if (visible) sleep$plan.include(bone);
    }
}
