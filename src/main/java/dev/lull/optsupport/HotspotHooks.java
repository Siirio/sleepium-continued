package dev.lull.optsupport;

import java.util.List;
import java.util.Map;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * The give-way of the hot-spot fixes (goal all-switches, 2026-12-08): each of them changes one method of the game or of
 * another mod, and is exact only while that method runs the code it was proven against. When another mod's mixin
 * changes that method too (any injector, overwrite or merged method there - not only a clash Mixin would refuse,
 * which MixinYield already handles), the fix is not applied and the log names the mod. The owner of a foreign target
 * (Wakes' own classes in Wakes' jar, C2ME's method that C2ME adds) is not "another mod". A selector with a descriptor
 * counts only for that overload; one without a descriptor counts for every overload of the name.
 */
public final class HotspotHooks {
    private HotspotHooks() {}

    /** one guarded method: target class (internal name), its names (Mojang and SRG), its descriptor (null: any), owners */
    private record Guard(String target, List<String> names, String desc, List<String> owners) {}

    private static final String ENTITY_TEST_GET = "(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V";
    /** the per-vertex calls of BufferBuilder that Re-Lib's slow path makes (VertexPacker.unpack(VertexConsumer)) */
    private static final List<String> VERTEX_CALLS = List.of("vertex", "color", "uv", "overlayCoords", "uv2", "normal", "endVertex", "defaultColor", "nextElement");

    private static final Map<String, List<Guard>> GUARDS = Map.of(
            "AutosaveOutsideLockMixin", List.of(new Guard("net/minecraft/server/level/ChunkMap", List.of("runOneChunkAutoSave"), "()Z", List.of("com.ishland.c2me."))),
            "PartLoopSkipMixin", List.of(new Guard("net/minecraft/world/level/Level", List.of("getEntities", "m_260826_"), ENTITY_TEST_GET, List.of())),
            "WakesTexturePoolMixin", List.of(new Guard("com/leclowndu93150/wakes/render/WakeTexture", List.of("<init>", "close"), null, List.of("com.leclowndu93150.wakes."))),
            "WhitecapColumnMemoMixin", List.of(new Guard("dev/fallingcloud/whitecap/field/WhitecapField", List.of("chunk"), null, List.of("dev.fallingcloud.whitecap.")),
                    new Guard("dev/fallingcloud/whitecap/render/TileStore", List.of("onFrame"), null, List.of("dev.fallingcloud.whitecap."))),
            "ReLibPairedFastMixin", List.of(new Guard("com/astemir/astemirlib/re/client/model/render/pipeline/batcher/QueuedModelVertexBatcher", List.of("flush"), null, List.of("com.astemir.")),
                    new Guard("com/astemir/astemirlib/re/client/shader/post/buffer/PostBufferSource$PairedVertexConsumer", VERTEX_CALLS, null, List.of("com.astemir.")),
                    new Guard("com/mojang/blaze3d/vertex/BufferBuilder", VERTEX_CALLS, null, List.of())),
            "IrisDimensionShareMixin", List.of(new Guard("net/irisshaders/iris/Iris", List.of("getCurrentDimension"), null, List.of("net.irisshaders."))));

    /** the guarded mixins whose give-way a bench run may switch off to measure exactness only (-Dlab.verify.<Name>.ignoreHooks) */
    private static boolean ignored(String simple) {
        return Boolean.getBoolean("lab.verify." + simple + ".ignoreHooks");
    }

    /** True (and one log line) when another mod changes a method this fix is proven against: the fix is not applied. */
    public static boolean givesWay(String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        List<Guard> guards = GUARDS.get(simple);
        if (guards == null) return false;
        for (Guard g : guards) {
            String by = foreign(g);
            if (by == null) continue;
            if (ignored(simple)) {
                System.out.println("[sleep/opt] " + simple + ": another mod changes " + g.target().replace('/', '.') + " (" + by + "); applied anyway for a check run (lab.verify." + simple + ".ignoreHooks)");
                continue;
            }
            System.out.println("[sleep/opt] " + simple + " not applied: another mod's mixin changes " + g.target().replace('/', '.') + "#" + String.join("/", g.names()) + " - by " + by + "; that code runs as before");
            return true;
        }
        return false;
    }

    /** "mod (Mixin), ..." of the foreign mixins on this guard's methods, or null */
    private static String foreign(Guard g) {
        java.util.Set<String> who = new java.util.TreeSet<>();
        java.util.Set<String> culprits = new java.util.LinkedHashSet<>();
        for (String n : g.names()) culprits.addAll(MixinTouch.culprits(g.target(), n));
        for (String c : culprits) {
            int tab = c.indexOf('\t');
            String mixin = c.substring(tab + 1);
            if (g.owners().stream().anyMatch(mixin::startsWith)) continue;
            if (g.desc() != null && !touchesOverload(mixin, g)) continue;
            who.add(c.substring(0, tab) + " (" + mixin.substring(mixin.lastIndexOf('.') + 1) + ")");
        }
        return who.isEmpty() ? null : String.join(", ", who);
    }

    /** whether this foreign mixin's selectors reach the guarded overload (no descriptor, or the same one); unreadable: yes */
    private static boolean touchesOverload(String mixin, Guard g) {
        ClassNode cn;
        try {
            cn = org.spongepowered.asm.service.MixinService.getService().getBytecodeProvider().getClassNode(mixin);
        } catch (Throwable t) {
            return true;
        }
        for (MethodNode m : cn.methods) {
            for (List<AnnotationNode> l : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (l == null) continue;
                for (AnnotationNode a : l) {
                    if (a.values == null) continue;
                    for (int i = 0; i + 1 < a.values.size(); i += 2) {
                        if (!"method".equals(a.values.get(i))) continue;
                        Object v = a.values.get(i + 1);
                        for (Object o : v instanceof List<?> list ? list : List.of(v)) {
                            String s = String.valueOf(o);
                            int paren = s.indexOf('(');
                            String name = MixinTouch.nameOf(s);
                            boolean nameHit = "*".equals(name) || g.names().contains(name) || g.names().stream().anyMatch(n -> MixinTouch.official(n).equals(name));
                            if (!nameHit) continue;
                            if (paren < 0 || s.substring(paren).equals(g.desc())) return true;
                        }
                    }
                }
            }
            if ((m.access & org.objectweb.asm.Opcodes.ACC_SYNTHETIC) == 0 && g.names().contains(m.name) && m.desc.equals(g.desc())) return true;   // a merged method of that overload
        }
        return false;
    }

    /** the check modes' log: one line per kind, then every 1000th (the counts stay exact) */
    /** the last time each check mode printed its running totals (at most one line per 20 s after the first three) */
    private static final java.util.concurrent.ConcurrentHashMap<String, Long> LAST_LOG = new java.util.concurrent.ConcurrentHashMap<>();

    public static void verifyLog(String name, String what, long count) {
        long now = System.nanoTime();
        Long last = LAST_LOG.get(name);
        if (count > 3 && last != null && now - last < 20_000_000_000L) return;
        LAST_LOG.put(name, now);
        System.out.println("[sleep/verify] " + name + ": " + what + " (" + count + ")");
    }
}
