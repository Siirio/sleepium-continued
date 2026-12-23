package dev.lull.leaks;

import dev.lull.optsupport.GameDefaults;
import dev.lull.optsupport.MixinYield;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** sleepium-leaks.mixins.json: one switch per mixin; none applies beside AllTheLeaks, and each gives way to a conflict. */
public final class LeakMixinPlugin implements IMixinConfigPlugin {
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
            case "EntityTickListMixin" -> LeakSwitches.fix("ticklist");
            case "ItemStackEntityMixin" -> LeakSwitches.fix("emptystack") || LeakSwitches.fix("framestacks");
            case "GeoArmorRendererMixin" -> LeakSwitches.fix("geckolib") && LeakSwitches.installed("geckolib");
            case "TrackedInstanceMixin" -> LeakSwitches.TRACKED.entrySet().stream()
                    .anyMatch(e -> LeakSwitches.fix(e.getKey()) && LeakSwitches.installed(e.getValue()));
            case "CrashTimerMixin" -> LeakSwitches.fix("crashutilities") && LeakSwitches.installed("crashutilities");
            case "DummyWorldProfilerMixin" -> LeakSwitches.fix("ldlib") && LeakSwitches.installed("ldlib");
            case "Ae2wtlibTabMixin" -> LeakSwitches.fix("ae2wtlib") && LeakSwitches.installed("ae2wtlib");
            case "EntityAllocationMixin" -> LeakSwitches.fix("entityalloc");
            case "ContainerAllocationMixin" -> LeakSwitches.fix("entityalloc");
            case "RecipeCrawlMapsMixin" -> LeakSwitches.fix("zeta") && LeakSwitches.installed("zeta");
            case "DroppedItemOwnerMixin" -> LeakSwitches.fix("aether") && LeakSwitches.installed("aether");
            case "SparkServerMixin" -> LeakSwitches.fix("spark") && LeakSwitches.installed("spark");
            case "FakeLevelListMixin" -> LeakSwitches.fix("moonlight") && LeakSwitches.installed("moonlight");
            default -> throw new IllegalStateException("no switch for " + mixinClassName);
        };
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
