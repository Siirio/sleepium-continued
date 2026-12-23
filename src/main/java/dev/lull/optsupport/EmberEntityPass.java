package dev.lull.optsupport;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/** Only single-material models. EmberLens owns the dispatcher wrapper and the final vertex format. */
final class EmberEntityPass {
    private static final boolean ENABLED = VertexTags.ON && !"false".equals(System.getProperty("lab.prender.ember"))
            && RenderHookScope.matches("oculus", "acf5a58b3b5223b8390602c88408fc84880fddc9d02c03c447c7886e312b2918");
    private static final Field LAYERS = layers();
    private static boolean reported;

    private EmberEntityPass() {}

    private static Field layers() {
        try {
            for (Field f : LivingEntityRenderer.class.getDeclaredFields()) {
                if (f.getType() == List.class && (f.getName().equals("layers") || f.getName().equals("f_115291_"))
                        && f.trySetAccessible()) return f;
            }
        } catch (RuntimeException unavailable) {
            return null;
        }
        return null;
    }

    static boolean eligible(Entity e, Object renderer) {
        if (!ENABLED || LAYERS == null || !(e instanceof LivingEntity living) || e.isPassenger() || e.isVehicle()
                || !living.getMainHandItem().isEmpty() || !living.getOffhandItem().isEmpty()
                || !(renderer instanceof LivingEntityRenderer<?, ?>)
                || !renderer.getClass().getName().startsWith("net.minecraft.client.renderer.entity.")
                || !e.getClass().getName().startsWith("net.minecraft.world.entity.")) return false;
        for (var armor : living.getArmorSlots()) if (!armor.isEmpty()) return false;
        var t = e.getType();
        if (t != EntityType.COW && t != EntityType.CHICKEN && t != EntityType.SQUID && t != EntityType.BAT
                && t != EntityType.RABBIT && t != EntityType.COD && t != EntityType.SALMON && t != EntityType.DOLPHIN
                && t != EntityType.TURTLE && t != EntityType.BEE && t != EntityType.FROG && t != EntityType.AXOLOTL
                && t != EntityType.PIG && t != EntityType.SHEEP && t != EntityType.CREEPER && t != EntityType.SPIDER) return false;
        try {
            var layers = (List<?>) LAYERS.get(renderer);
            for (int i = 0; i < layers.size(); i++) {
                switch (layers.get(i).getClass().getName()) {
                    case "net.minecraft.client.renderer.entity.layers.SaddleLayer",
                         "net.minecraft.client.renderer.entity.layers.SheepFurLayer",
                         "net.minecraft.client.renderer.entity.layers.CreeperPowerLayer",
                         "net.minecraft.client.renderer.entity.layers.SpiderEyesLayer" -> { }
                    default -> { return false; }
                }
            }
            return true;
        } catch (IllegalAccessException | RuntimeException unavailable) {
            return false;
        }
    }

    // iris$beginEntityRender returns a lambda capturing exactly the source passed into the dispatcher.
    private static final ClassValue<java.util.Optional<Field>> WRAPPER = new ClassValue<>() {
        @Override protected java.util.Optional<Field> computeValue(Class<?> type) {
            if (type.isHidden() && type.isSynthetic() && type.getNestHost() == EntityRenderDispatcher.class) {
                Field[] fields = type.getDeclaredFields();
                if (fields.length == 1 && fields[0].getType() == MultiBufferSource.class && fields[0].trySetAccessible())
                    return java.util.Optional.of(fields[0]);
            }
            return java.util.Optional.empty();
        }
    };

    static boolean matches(MultiBufferSource actual, MultiBufferSource source) {
        if (actual == source) return true;
        try {
            Field field = WRAPPER.get(actual.getClass()).orElse(null);
            return field != null && field.get(actual) == source;
        } catch (IllegalAccessException | RuntimeException unavailable) {
            return false;
        }
    }

    static boolean bind(RenderCache.Rec rec) {
        if (rec.runN != rec.types.size()) return false;
        for (int i = 0; i < rec.runN; i++) {
            if (rec.runCount[i] != 1 || rec.runAt[i] != 0) return false;
        }
        if (rec.runN != 0) {
            VertexTags.read(rec.runTag, 0);
            for (int i = 1; i < rec.runN; i++) System.arraycopy(rec.runTag, 0, rec.runTag, 3 * i, 3);
        }
        return true;
    }

    static void merged() {
        if (reported) return;
        reported = true;
        System.out.println("[sleep/opt] EmberLens: first worker model merged inside the shader dispatcher");
    }
}
