// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.lull.merged.geofast.BonePlan;
import dev.lull.merged.geofast.PlanProvider;
import dev.lull.merged.geofast.Visit;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.util.RenderUtils;

/** GeoRenderer's bone walk, leaving out the subtrees the renderer's plan says are not drawn (armour: other slots). */
@Mixin(value = GeoRenderer.class, remap = false)
@SuppressWarnings("unchecked")
public interface GeoFastWalkMixin<T extends GeoAnimatable> extends PlanProvider {
    /**
     * @author gbf (com.moepus), ported
     * @reason bones that are not drawn are not walked
     */
    @Overwrite
    default void actuallyRender(PoseStack poseStack, T animatable, BakedGeoModel model, RenderType renderType,
            MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight,
            int packedOverlay, float red, float green, float blue, float alpha) {
        GeoRenderer<T> renderer = (GeoRenderer<T>) this;
        BonePlan plan = sleep$getBonePlan();
        List<GeoBone> bones = model.topLevelBones();
        plan.prepare(model, !renderer.getRenderLayers().isEmpty());
        renderer.updateAnimatedTextureFrame(animatable);
        for (int i = 0, size = bones.size(); i < size; i++) {
            GeoBone bone = bones.get(i);
            if (plan.classify(bone) != Visit.SKIP_SUBTREE) {
                renderer.renderRecursively(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick,
                        packedLight, packedOverlay, red, green, blue, alpha);
            }
        }
    }

    /**
     * @author gbf (com.moepus), ported
     * @reason a bone on the way to a drawn one is only transformed
     */
    @Overwrite
    default void renderRecursively(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType,
            MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight,
            int packedOverlay, float red, float green, float blue, float alpha) {
        GeoRenderer<T> renderer = (GeoRenderer<T>) this;
        Visit visit = sleep$getBonePlan().classify(bone);
        if (visit == Visit.SKIP_SUBTREE) return;
        poseStack.pushPose();
        RenderUtils.prepMatrixForBone(poseStack, bone);
        if (visit == Visit.RENDER) {
            renderer.renderCubesOfBone(poseStack, bone, buffer, packedLight, packedOverlay, red, green, blue, alpha);
            if (!isReRender) {
                renderer.applyRenderLayersForBone(poseStack, animatable, bone, renderType, bufferSource, buffer, partialTick,
                        packedLight, packedOverlay);
            }
        }
        renderer.renderChildBones(poseStack, animatable, bone, renderType, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }

    /**
     * @author gbf (com.moepus), ported
     * @reason bones that are not drawn are not walked
     */
    @Overwrite
    default void renderChildBones(PoseStack poseStack, T animatable, GeoBone bone, RenderType renderType,
            MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender, float partialTick, int packedLight,
            int packedOverlay, float red, float green, float blue, float alpha) {
        if (bone.isHidingChildren()) return;
        GeoRenderer<T> renderer = (GeoRenderer<T>) this;
        BonePlan plan = sleep$getBonePlan();
        List<GeoBone> children = bone.getChildBones();
        for (int i = 0, size = children.size(); i < size; i++) {
            GeoBone child = children.get(i);
            if (plan.classify(child) != Visit.SKIP_SUBTREE) {
                renderer.renderRecursively(poseStack, animatable, child, renderType, bufferSource, buffer, isReRender, partialTick,
                        packedLight, packedOverlay, red, green, blue, alpha);
            }
        }
    }
}
