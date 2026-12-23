package dev.lull.leaks;

import dev.lull.leaks.ReleaseRules.When;
import dev.lull.optsupport.adaptive.VisibilityCache;
import dev.lull.optsupport.sleep.EntitySleep;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;

/** The client's releases: leaving a world, changing dimension, a new player object. */
public final class ClientReleases {
    private ClientReleases() {}

    /** GeckoLib's armor renderers (GeoArmorRendererMixin): held by their items, each keeps the last wearer */
    private static final Set<Object> ARMOR_RENDERERS = Collections.newSetFromMap(Collections.synchronizedMap(new WeakHashMap<>()));
    private static int ticks;

    public static void armorRenderer(Object renderer) {
        ARMOR_RENDERERS.add(renderer);
    }

    static void register(IEventBus bus) {
        bus.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.Clone.class,
                e -> ReleaseRules.run(When.CLIENT_CLONE, e.getOldPlayer()));
        bus.addListener(EventPriority.NORMAL, false, ClientPlayerNetworkEvent.LoggingOut.class,
                e -> ReleaseRules.run(When.CLIENT_LOGOUT, e.getPlayer()));
        bus.addListener(EventPriority.NORMAL, false, TickEvent.ClientTickEvent.class, ClientReleases::tick);
    }

    private static void tick(TickEvent.ClientTickEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (event.phase != TickEvent.Phase.END || level == null || ++ticks % VanillaReleases.DAMAGE_EVERY != 0) return;
        if (LeakSwitches.fix("lastdamage"))
            VanillaReleases.safely("lastdamage", () -> VanillaReleases.forgetOldDamage(level.entitiesForRendering()));
    }

    /** the client's level is about to be replaced or left (Forge posts its Unload first, the level still current) */
    static void levelGone(ClientLevel gone) {
        VisibilityCache.unload(gone);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != gone) return;   // a mod's own stand-in level
        if (LeakSwitches.fix("hitresult")) {
            mc.crosshairPickEntity = null;
            mc.hitResult = null;
        }
        if (LeakSwitches.fix("framestacks")) VanillaReleases.safely("framestacks", () -> VanillaReleases.releaseStacks(gone));
        Renderers wanted = new Renderers(LeakSwitches.fix("dragonmodel") && !LeakSwitches.installed("modernfix"),
                LeakSwitches.fix("geckolib") && LeakSwitches.installed("geckolib"),
                LeakSwitches.fix("corpse") && LeakSwitches.installed("corpse"),
                LeakSwitches.fix("etf") && LeakSwitches.installed("entity_texture_features"));
        VanillaReleases.safely("renderers", () -> renderers(wanted));
        if (wanted.geckolib()) VanillaReleases.safely("geckolib", ClientReleases::armorRenderers);
        ReleaseRules.run(When.CLIENT_GONE, gone);
        if (LeakSwitches.on("ownentitysleep") && EntitySleep.ON)
            VanillaReleases.safely("ownentitysleep", () -> EntitySleep.release(true, gone));
    }

    private static void armorRenderers() {
        List<Object> armor;
        synchronized (ARMOR_RENDERERS) {
            armor = new ArrayList<>(ARMOR_RENDERERS);
        }
        for (Object renderer : armor) release(renderer, "currentEntity");
    }

    private record Renderers(boolean dragon, boolean geckolib, boolean corpse, boolean etf) {}

    /** what the game's one renderer per type keeps of the last thing it drew */
    private static void renderers(Renderers wanted) {
        if (!(wanted.dragon() || wanted.geckolib() || wanted.corpse() || wanted.etf())) return;
        Minecraft mc = Minecraft.getInstance();
        for (Object renderer : held(EntityRenderDispatcher.class, mc.getEntityRenderDispatcher(), EntityRenderer.class)) {
            if (wanted.dragon() && renderer instanceof EnderDragonRenderer dragon) releaseDragon(dragon);
            if (wanted.geckolib() && isA(renderer, "software.bernie.geckolib.renderer.GeoEntityRenderer"))
                release(renderer, "animatable");
            if (wanted.geckolib() && isA(renderer, "software.bernie.geckolib.renderer.GeoReplacedEntityRenderer"))
                release(renderer, "currentEntity");
            if (wanted.corpse() && isA(renderer, "de.maxhenkel.corpse.entities.CorpseRenderer")) {
                empty(renderer, "players");
                empty(renderer, "skeletons");
            }
            if (wanted.etf() && isA(renderer, "net.minecraft.client.renderer.entity.player.PlayerRenderer"))
                release(renderer, "etf$ETFPlayerTexture");
        }
        if (!wanted.geckolib()) return;
        BlockEntityRenderDispatcher blocks = mc.getBlockEntityRenderDispatcher();
        for (Object renderer : held(BlockEntityRenderDispatcher.class, blocks, BlockEntityRenderer.class)) {
            if (isA(renderer, "software.bernie.geckolib.renderer.GeoBlockRenderer")) release(renderer, "animatable");
        }
    }

    private static List<Object> held(Class<?> owner, Object dispatcher, Class<?> renderer) {
        List<Object> found = new ArrayList<>();
        for (Field f : VanillaReleases.fieldsOf(owner, Map.class)) {
            if (VanillaReleases.read(f, dispatcher) instanceof Map<?, ?> map) {
                for (Object value : map.values()) if (renderer.isInstance(value)) found.add(value);
            }
        }
        return found;
    }

    private static boolean isA(Object o, String type) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) if (c.getName().equals(type)) return true;
        return false;
    }

    /** a field of a mod's renderer set to null; a version without it (or its feature off) is left alone */
    private static void release(Object holder, String name) {
        try {
            StaticRefs.field(holder.getClass(), name).set(holder, null);
        } catch (NoSuchFieldException absent) {
            // nothing of this name to release
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(holder.getClass().getName() + "." + name, e);
        }
    }

    /** a cache of a mod's renderer asked to clear itself */
    private static void empty(Object holder, String name) {
        try {
            Object cache = StaticRefs.field(holder.getClass(), name).get(holder);
            if (cache != null) cache.getClass().getMethod("clear").invoke(cache);
        } catch (NoSuchFieldException absent) {
            // nothing of this name to release
        } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            throw new IllegalStateException(holder.getClass().getName() + "." + name, e);
        }
    }

    private static void releaseDragon(EnderDragonRenderer renderer) {
        for (Field model : VanillaReleases.fieldsOf(EnderDragonRenderer.class, EntityModel.class)) {
            Object held = VanillaReleases.read(model, renderer);
            if (held == null) continue;
            for (Field dragon : VanillaReleases.fieldsOf(held.getClass(), EnderDragon.class)) VanillaReleases.write(dragon, held, null);
        }
    }
}
