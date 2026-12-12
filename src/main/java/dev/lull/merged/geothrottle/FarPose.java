package dev.lull.merged.geothrottle;

import java.util.concurrent.atomic.LongAdder;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationProcessor;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.object.DataTicket;

/**
 * The pose of a far GeckoLib entity, kept for 50 ms. Bones belong to the model and are shared by all its entities, so
 * skipping the animation alone would give an entity another one's pose: the entity's own bone values are stored after
 * its animation and written back when it is skipped. Players, bosses (150 health and more) and the entity looked at are
 * always computed. Own code; the idea and the distances are those of GeckoLib Animation Optimizer.
 * -Dlab.merged.geothrottle.blocks (32), .fps (20); -Dsleep.geo.report=true logs the counts.
 */
public final class FarPose {
    private static final Logger LOG = LoggerFactory.getLogger("Sleepium far animation");
    private static final double FAR = sq(number("lab.merged.geothrottle.blocks", 32));
    private static final long EVERY = (long) (1e9 / Math.max(1, number("lab.merged.geothrottle.fps", 20)));
    private static final float BOSS_HEALTH = 150;
    private static final boolean REPORT = Boolean.getBoolean("sleep.geo.report");
    private static final LongAdder COMPUTED = new LongAdder(), REUSED = new LongAdder();
    private static volatile long reported;

    @SuppressWarnings("unchecked")
    private static final DataTicket<FarPose> TICKET = new DataTicket<>("sleepium:far_pose", FarPose.class);

    private AnimationProcessor<?> processor;
    private CoreGeoBone[] bones;
    private float[] values;
    private long time;

    private static double number(String key, int fallback) {
        return Integer.getInteger(key, fallback);
    }

    private static double sq(double v) {
        return v * v;
    }

    private static boolean far(GeoAnimatable animatable, AnimationState<?> state) {
        Entity entity = animatable instanceof Entity self ? self : state.getData(DataTickets.ENTITY);
        if (entity == null || entity instanceof Player) return false;
        Minecraft mc = Minecraft.getInstance();
        if (!mc.gameRenderer.getMainCamera().isInitialized()) return false;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        if (entity.distanceToSqr(eye) <= FAR) return false;
        if (entity instanceof LivingEntity living && living.getMaxHealth() >= BOSS_HEALTH) return false;
        var look = mc.gameRenderer.getMainCamera().getLookVector();
        Vec3 end = eye.add(look.x() * 256, look.y() * 256, look.z() * 256);
        return entity.getBoundingBox().inflate(0.5).clip(eye, end).isEmpty();
    }

    /** writes the stored pose back into the shared bones: whether the animation can be left out */
    public static boolean reuse(AnimationProcessor<?> processor, GeoAnimatable animatable, AnimatableManager<?> manager,
                                AnimationState<?> state) {
        if (manager.isFirstTick() || processor.reloadAnimations) return false;
        FarPose pose = manager.getData(TICKET);
        if (pose == null || pose.processor != processor || System.nanoTime() - pose.time >= EVERY) return false;
        if (!far(animatable, state)) return false;
        CoreGeoBone[] bones = pose.bones;
        if (bones.length != processor.getRegisteredBones().size()
                || processor.getBone(bones[0].getName()) != bones[0]) return false;   // another model's bones now
        float[] v = pose.values;
        for (int i = 0, k = 0; i < bones.length; i++, k += 9) {
            CoreGeoBone bone = bones[i];
            bone.updateRotation(v[k], v[k + 1], v[k + 2]);
            bone.updatePosition(v[k + 3], v[k + 4], v[k + 5]);
            bone.updateScale(v[k + 6], v[k + 7], v[k + 8]);
            bone.resetStateChanges();   // as the skipped call would have left them
        }
        if (REPORT) count(REUSED);
        return true;
    }

    /** after the animation was computed: the entity's pose, if it is far */
    public static void keep(AnimationProcessor<?> processor, GeoAnimatable animatable, AnimatableManager<?> manager,
                            AnimationState<?> state) {
        if (REPORT) count(COMPUTED);
        if (!far(animatable, state)) return;
        var registered = processor.getRegisteredBones();
        int n = registered.size();
        if (n == 0) return;
        FarPose pose = manager.getData(TICKET);
        if (pose == null) {
            pose = new FarPose();
            manager.setData(TICKET, pose);
        }
        if (pose.bones == null || pose.bones.length != n) {
            pose.bones = new CoreGeoBone[n];
            pose.values = new float[n * 9];
        }
        float[] v = pose.values;
        int i = 0, k = 0;
        for (CoreGeoBone bone : registered) {
            pose.bones[i++] = bone;
            v[k++] = bone.getRotX();
            v[k++] = bone.getRotY();
            v[k++] = bone.getRotZ();
            v[k++] = bone.getPosX();
            v[k++] = bone.getPosY();
            v[k++] = bone.getPosZ();
            v[k++] = bone.getScaleX();
            v[k++] = bone.getScaleY();
            v[k++] = bone.getScaleZ();
        }
        pose.processor = processor;
        pose.time = System.nanoTime();
    }

    private static void count(LongAdder what) {
        what.increment();
        long now = System.nanoTime();
        if (now - reported > 5_000_000_000L) {
            reported = now;
            LOG.info("animations computed {}, poses reused {}", COMPUTED.sum(), REUSED.sum());
        }
    }
}
