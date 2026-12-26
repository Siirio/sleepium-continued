package dev.lull.merged.ferritecore;

import dev.lull.optsupport.GameDefaults;
import dev.lull.optsupport.MixinYield;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * sleepium-ferritecore.mixins.json: one switch per mechanism; nothing applies beside FerriteCore itself, and each mixin
 * gives way to another mod's conflicting one.
 */
public final class FerritePlugin implements IMixinConfigPlugin {
    static {
        GameDefaults.ensure();
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return wanted(mixinClassName)
                && !MixinYield.yields(targetClassName, mixinClassName)
                && !MixinYield.needsYielded(mixinClassName)
                && !unsafeToShare(mixinClassName);
    }

    /** a shared multipart model is read by several chunk threads: no sharing where its lock gives way to another mod */
    private static boolean unsafeToShare(String mixinClassName) {
        String builder = "FerriteMultiPartBuilderMixin";
        if (!mixinClassName.endsWith(builder)) return false;
        String lock = mixinClassName.substring(0, mixinClassName.length() - builder.length()) + "FerriteMultiPartLockMixin";
        return MixinYield.wouldYield("net.minecraft.client.resources.model.MultiPartBakedModel", lock);
    }

    private static boolean wanted(String mixinClassName) {
        LoadingModList mods = LoadingModList.get();
        if (mods != null && mods.getModFileById("ferritecore") != null) return false;
        return switch (mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1)) {
            case "FerriteStateMixin", "FerriteModernFixWarningMixin" -> Switches.NEIGHBORS || Switches.PROPERTY_MAPS;
            case "FerriteStateDefinitionMixin" -> Switches.NEIGHBORS;
            case "FerriteFaceSturdyMixin" -> Switches.on("facesturdy");
            case "FerriteKeyValueConditionMixin", "FerriteAndConditionMixin", "FerriteOrConditionMixin" -> Switches.on("predicates");
            case "FerriteMultiPartBuilderMixin", "FerriteMultiPartLockMixin" -> Switches.on("multipart");
            case "FerriteModelManagerMixin" -> Switches.on("predicates") || Switches.on("multipart") || Switches.on("quads");
            case "FerriteQuadMixin" -> Switches.on("quads");
            case "FerriteShapeMixin" -> Switches.on("shapes");
            case "FerriteModelVariantMixin" -> Switches.on("modelstrings");
            case "FerriteModelListsMixin" -> Switches.on("modellists");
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
