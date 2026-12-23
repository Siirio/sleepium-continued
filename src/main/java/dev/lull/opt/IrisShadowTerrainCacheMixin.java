package dev.lull.opt;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.lull.optsupport.ShadowTerrainCache;
import net.irisshaders.iris.gui.option.IrisVideoSettings;
import net.irisshaders.iris.mixin.LevelRendererAccessor;
import net.irisshaders.iris.shadows.ShadowRenderTargets;
import net.irisshaders.iris.shadows.ShadowRenderer;
import net.irisshaders.iris.shadows.frustum.BoxCuller;
import net.irisshaders.iris.shadows.frustum.FrustumHolder;
import net.irisshaders.iris.shadows.frustum.advanced.AdvancedShadowCullingFrustum;
import net.irisshaders.iris.shadows.frustum.advanced.ReversedAdvancedShadowCullingFrustum;
import net.irisshaders.iris.shadows.frustum.fallback.BoxCullingFrustum;
import net.irisshaders.iris.shadows.frustum.fallback.NonCullingFrustum;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The shadow pass in two layers (ShadowTerrainCache): the terrain layers come from a kept image while nothing they
 * depend on changed, the entities, block entities and translucent terrain are drawn every frame as before, from the
 * terrain visibility of that frame. The terrain is drawn (on the frames that draw it) for the whole shadow volume, not
 * just what the player's view sees, so the kept image stays right when the player turns; the entities keep the
 * view-culled frustum. A frame served from the image runs the shader mod's own frustum and visibility unchanged.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.shadows.ShadowRenderer", remap = false)
public abstract class IrisShadowTerrainCacheMixin {
    @Shadow
    private float halfPlaneLength;
    @Shadow
    private float intervalSize;
    @Shadow
    private int resolution;
    @Shadow
    private float renderDistanceMultiplier;
    @Shadow
    private ShadowRenderTargets targets;

    /** the view-culled frustum of this frame, set aside when the terrain's was widened, for the entities */
    @org.spongepowered.asm.mixin.Unique
    private Frustum sleep$entityFrustum;
    @org.spongepowered.asm.mixin.Unique
    private String sleep$entityDistanceInfo, sleep$entityCullingInfo;
    @org.spongepowered.asm.mixin.Unique
    private int sleep$layer;
    /** this frame's terrain goes through the kept image */
    @org.spongepowered.asm.mixin.Unique
    private boolean sleep$active;

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/irisshaders/iris/shadows/ShadowRenderer;createShadowFrustum(FLnet/irisshaders/iris/shadows/frustum/FrustumHolder;)Lnet/irisshaders/iris/shadows/frustum/FrustumHolder;"))
    private FrustumHolder sleep$wholeVolume(ShadowRenderer self, float multiplier, FrustumHolder holder, Operation<FrustumHolder> original) {
        FrustumHolder made = original.call(self, multiplier, holder);
        sleep$entityFrustum = null;
        sleep$active = ShadowTerrainCache.eligible(this, targets) && !(made.getFrustum() instanceof ReversedAdvancedShadowCullingFrustum);
        if (sleep$active && made.getFrustum() instanceof AdvancedShadowCullingFrustum
                && ShadowTerrainCache.useNativeFrustum()) sleep$active = false;
        if (!sleep$active) return made;
        // the shadow modelview, its camera and the render distance are set by now: is the kept image this frame's terrain?
        boolean hit = ShadowTerrainCache.decide(ShadowRenderer.MODELVIEW, ShadowRenderer.MODELVIEW_CAMERA, intervalSize,
                halfPlaneLength, resolution, ShadowRenderer.renderDistance);
        // a frame served from the image keeps the shader mod's own frustum: its visibility, translucent layer, block
        // entities and entities are what they always were; only the three terrain layers come from the image
        if (hit || !(made.getFrustum() instanceof AdvancedShadowCullingFrustum)) return made;   // (a frustum of the pack's own distance or none does not follow the view: the image is right as it is)
        double distance = multiplier < 0 ? IrisVideoSettings.shadowDistance * 16.0 : halfPlaneLength * multiplier;
        sleep$entityFrustum = made.getFrustum();
        sleep$entityDistanceInfo = made.getDistanceInfo();
        sleep$entityCullingInfo = made.getCullingInfo();
        // the box is a cell of the pack's interval wider on every side: the kept image serves the whole cell
        double reach = distance + 2.0 * Math.max(intervalSize, 0) + 16.0;
        if (reach >= Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0)
            return made.setInfo(new NonCullingFrustum(), sleep$entityDistanceInfo, "whole shadow volume (shadow terrain image)");
        ShadowTerrainCache.reach(reach);
        return made.setInfo(new BoxCullingFrustum(new BoxCuller(reach)), sleep$entityDistanceInfo, "whole shadow volume (shadow terrain image)");
    }

    /** the entities were culled by the player's view before: they still are */
    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/irisshaders/iris/shadows/frustum/FrustumHolder;setInfo(Lnet/minecraft/client/renderer/culling/Frustum;Ljava/lang/String;Ljava/lang/String;)Lnet/irisshaders/iris/shadows/frustum/FrustumHolder;"))
    private FrustumHolder sleep$entityFrustum(FrustumHolder holder, Frustum frustum, String distanceInfo, String cullingInfo, Operation<FrustumHolder> original) {
        if (sleep$entityFrustum != null) return original.call(holder, sleep$entityFrustum, sleep$entityDistanceInfo, sleep$entityCullingInfo);
        return original.call(holder, frustum, distanceInfo, cullingInfo);
    }

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/irisshaders/iris/mixin/LevelRendererAccessor;invokeSetupRender(Lnet/minecraft/client/Camera;Lnet/minecraft/client/renderer/culling/Frustum;ZZ)V"))
    private void sleep$setup(LevelRendererAccessor levelRenderer, Camera camera, Frustum frustum, boolean a, boolean b, Operation<Void> original) {
        sleep$layer = 0;
        original.call(levelRenderer, camera, frustum, a, b);   // every frame: the translucent layer and the block entities draw from this visibility
    }

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/irisshaders/iris/mixin/LevelRendererAccessor;invokeRenderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V"))
    private void sleep$solid(LevelRendererAccessor levelRenderer, RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, Operation<Void> original) {
        layer(levelRenderer, type, pose, x, y, z, projection, original);
    }

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 1,
            target = "Lnet/irisshaders/iris/mixin/LevelRendererAccessor;invokeRenderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V"))
    private void sleep$cutout(LevelRendererAccessor levelRenderer, RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, Operation<Void> original) {
        layer(levelRenderer, type, pose, x, y, z, projection, original);
    }

    @WrapOperation(method = "renderShadows", at = @At(value = "INVOKE", ordinal = 2,
            target = "Lnet/irisshaders/iris/mixin/LevelRendererAccessor;invokeRenderChunkLayer(Lnet/minecraft/client/renderer/RenderType;Lcom/mojang/blaze3d/vertex/PoseStack;DDDLorg/joml/Matrix4f;)V"))
    private void sleep$mipped(LevelRendererAccessor levelRenderer, RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, Operation<Void> original) {
        layer(levelRenderer, type, pose, x, y, z, projection, original);
        if (sleep$active && !ShadowTerrainCache.hit()) ShadowTerrainCache.capture(targets);
    }

    private void layer(LevelRendererAccessor levelRenderer, RenderType type, PoseStack pose, double x, double y, double z, Matrix4f projection, Operation<Void> original) {
        if (sleep$active && ShadowTerrainCache.hit()) {
            if (sleep$layer++ == 0) ShadowTerrainCache.restore(targets);   // the three layers come as one image
            return;
        }
        original.call(levelRenderer, type, pose, x, y, z, projection);
    }
}
