package dev.lull.optsupport;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Which normal (_n) and specular (_s) pictures the loaded packs hold, listed once per resource manager. Emberlens asks
 * the manager for the _n and _s picture of every sprite of every atlas and almost all answers are "none": each answer
 * walks every pack, and with LightLoad's lookup index the walk waited 12-20 s in one frame. One listing answers all of
 * them with the same result as the lookups (a picture exists in some pack exactly when the listing holds it).
 */
public final class PbrIndex {
    private static ResourceManager manager;
    private static Set<ResourceLocation> held;

    private PbrIndex() {
    }

    /**
     * @return false: the pictures of the packs do not hold this location, the lookup would find nothing; true: ask the
     *         manager as before (also for a location outside the folders listed)
     */
    public static synchronized boolean may(ResourceManager resources, ResourceLocation location) {
        String path = location.getPath();
        boolean listed = path.startsWith("textures/") || path.startsWith("optifine/");
        if (!listed) return true;
        if (manager != resources) {
            Set<ResourceLocation> found = new HashSet<>();
            for (String root : new String[] {"textures", "optifine"})
                found.addAll(resources.listResources(root, l -> l.getPath().endsWith("_n.png") || l.getPath().endsWith("_s.png")).keySet());
            held = found;
            manager = resources;
        }
        return held.contains(location);
    }
}
