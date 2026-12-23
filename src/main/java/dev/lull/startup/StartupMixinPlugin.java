package dev.lull.startup;

import dev.lull.optsupport.GameDefaults;
import dev.lull.optsupport.MixinTouch;
import dev.lull.optsupport.MixinYield;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * sleepium-startup.mixins.json: one switch per part, -Dlab.startup.&lt;name&gt;=true (defaults.txt); each mixin gives way
 * to another mod's conflicting one.
 */
public final class StartupMixinPlugin implements IMixinConfigPlugin {
    static {
        GameDefaults.ensure();
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return wanted(mixinClassName)
                && !MixinYield.yields(targetClassName, mixinClassName)
                && !MixinYield.needsYielded(mixinClassName);
    }

    private static boolean wanted(String mixinClassName) {
        return switch (mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1)) {
            case "ChannelIdWarmupMixin" -> Boolean.getBoolean("lab.startup.channelids");
            // ModernFix keeps its own index of the same jars
            case "ModPackIndexMixin" -> Boolean.getBoolean("lab.startup.modpackindex") && !installed("modernfix");
            // the start's log (no change to what loads): reload listeners' times, model events, recipes, the summary at the menu
            case "ReloadMarksMixin" -> Boolean.getBoolean("lab.startup.reloadmarks");
            case "BakeMarksMixin", "DiagonalMarksMixin" -> Boolean.getBoolean("lab.startup.bakemarks");
            case "RecipeMarksMixin" -> Boolean.getBoolean("lab.startup.recipemarks");
            case "MenuSummaryMixin" -> Boolean.getBoolean("lab.startup.summary");
            // the sort of SuffixArray.generate kept on disk by a hash of its input (EMI's search bake, the creative search)
            case "SuffixArrayCacheMixin" -> Boolean.getBoolean("lab.startup.searchcache") && !touchedByOthers("net/minecraft/client/searchtree/SuffixArray");
            default -> throw new IllegalStateException("no switch for " + mixinClassName);
        };
    }

    /** another mod's mixin on the class: its change could alter what the sort is given or leaves, so the cache stands aside */
    private static boolean touchedByOthers(String internalName) {
        try {
            var others = MixinTouch.culpritsOnClass(internalName);
            if (others.isEmpty()) return false;
            System.out.println("[sleep/startup] search index cache not applied: another mod's mixin is on " + internalName + " (" + others + ")");
            return true;
        } catch (Throwable unreadable) {
            return true;
        }
    }

    private static boolean installed(String modId) {
        LoadingModList mods = LoadingModList.get();
        return mods != null && mods.getModFileById(modId) != null;
    }

    @Override
    public void onLoad(String mixinPackage) {
        MixinYield.prepass(mixinPackage, (target, mixin) -> wanted(mixin));
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
