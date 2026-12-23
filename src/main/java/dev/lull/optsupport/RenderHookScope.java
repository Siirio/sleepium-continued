package dev.lull.optsupport;

import java.io.IOException;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.player.Player;

/**
 * These particular dispatcher hooks handle players, saddles or seats. Only their LivingEntityRenderer.render
 * overlap can be isolated. Recheck the actual artefact before relying on the inspected hooks.
 */
final class RenderHookScope {
    private record Source(String mod, String sha256) {}
    private static final Map<String, Source> AUDITED = Map.of(
            "quickskin.mixins.json", new Source("quickskin", "2daf353ee18a93daf5d9269069e3df72455c865c6ac78770f3072602257bfc07"),
            "ec_ad.mixins.json", new Source("ec_ad", "0f21510c703273817a16e08166052b83b9fbbf99bf38dd0bf223d978cf7452e6"),
            "icys_better_horses.mixins.json", new Source("icys_better_horses", "eb7bdbf9b9c053f26a5ecf5086a4aca27818ce82ee3f350e4ffced02a611ed4f"),
            "playerAnimator-common.mixins.json", new Source("playeranimator", "90d9965cb9efdbda29fdc5610be3914cf7008bf5c392ff34f7ab25f96a852691"),
            "casualswing.client.mixins.json", new Source("casualswing", "03ecffac42fb227796175720883894f84e468accbf2f0583dbe7fb39a7594fbe"));

    private static final Map<String, Boolean> checked = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean scoped;
    private static boolean quickSkin;

    // WorldPose.drawn clears the shared binding. No concurrent model draws during a local or remote preview.
    private static final class Preview {
        static final java.lang.invoke.MethodHandle LOCAL = query("immersive.ImmersiveMode", "posesPlayer");
        static final java.lang.invoke.MethodHandle REMOTE = query("rendering.WorldPose", "posesOthers");

        static java.lang.invoke.MethodHandle query(String owner, String name) {
            try {
                Class<?> c = Class.forName("com.quickskin.mod.client." + owner, false, RenderHookScope.class.getClassLoader());
                return java.lang.invoke.MethodHandles.publicLookup().findStatic(c, name, java.lang.invoke.MethodType.methodType(boolean.class));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
                return null;
            }
        }

        static boolean active() {
            if (LOCAL == null || REMOTE == null) return true;
            try {
                return (boolean) LOCAL.invokeExact() || (boolean) REMOTE.invokeExact();
            } catch (Throwable unavailable) {
                return true;
            }
        }
    }

    static boolean covers(String config, String target, String method) {
        if (!target.equals("net/minecraft/client/renderer/entity/LivingEntityRenderer") || !method.equals("render")
                || !AUDITED.containsKey(config) || !EmfAdapter.active()) return false;
        if (!checked.computeIfAbsent(config, RenderHookScope::verify)) return false;
        if (config.equals("quickskin.mixins.json")) quickSkin = true;
        scoped = true;
        return true;
    }

    private static boolean verify(String config) {
        Source source = AUDITED.get(config);
        return matches(source.mod(), source.sha256());
    }

    static boolean matches(String mod, String sha256) {
        try {
            var file = net.minecraftforge.fml.loading.LoadingModList.get().getModFileById(mod);
            if (file == null) return false;
            MessageDigest hash = MessageDigest.getInstance("SHA-256");
            try (var input = Files.newInputStream(file.getFile().getFilePath())) {
                byte[] data = new byte[32768];
                for (int n; (n = input.read(data)) != -1;) hash.update(data, 0, n);
            }
            return sha256.equals(HexFormat.of().formatHex(hash.digest()));
        } catch (IOException | NoSuchAlgorithmException | RuntimeException unavailable) {
            return false;
        }
    }

    static boolean mainThreadOnly(Entity entity) {
        return scoped && (entity instanceof Player || entity instanceof AbstractHorse || entity.isPassenger()
                || entity.isVehicle() || quickSkin && Preview.active() || !entity.getClass().getName().startsWith("net.minecraft."));
    }
}
