// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.geomixin;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.util.RenderUtils;

@Mixin(value = RenderUtils.class, remap = false)
public abstract class GeoFastUtilsMixin {
    /**
     * @author gbf (com.moepus), ported
     * @reason one rotation instead of three
     */
    @Overwrite
    public static void rotateMatrixAroundBone(PoseStack poseStack, CoreGeoBone bone) {
        if (bone.getRotZ() != 0.0F || bone.getRotY() != 0.0F || bone.getRotX() != 0.0F) {
            poseStack.mulPose(new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX()));
        }
    }

    /**
     * @author gbf (com.moepus), ported
     * @reason a bone's matrix is affine: adding to the translation column is the same as translateLocal
     */
    @Overwrite
    public static Matrix4f translateMatrix(Matrix4f matrix, Vector3f vector) {
        return matrix.m30(matrix.m30() + vector.x).m31(matrix.m31() + vector.y).m32(matrix.m32() + vector.z);
    }
}
