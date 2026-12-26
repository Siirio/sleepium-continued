package dev.lull.nat.blend;

import dev.lull.nat.NativeLoader;
import dev.lull.optsupport.GameDefaults;
import java.util.List;
import java.util.Set;
import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * sleepium-native-blend.mixins.json: animated-texture frame blending of GeckoLib and KnightLib in Rust. On by default,
 * -Dlab.native.blend=false switches it off. On a computer the library is not built for, left out; else with the mod
 * installed and the switch on an unusable library stops the game (NativeLoader.require). Decided once, at startup.
 */
public final class BlendMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        GameDefaults.ensure();
        if (!Boolean.parseBoolean(System.getProperty("lab.native.blend", "true"))) return false;
        String mod = mixinClassName.endsWith("GeckoBlendMixin") ? "geckolib" : "knightlib";
        LoadingModList mods = LoadingModList.get();
        if (mods == null || mods.getModFileById(mod) == null) return false;
        if (NativeLoader.hardwareProblem() != null) return false;
        NativeLoader.require("native texture blending for " + mod + " (-Dlab.native.blend=false switches it off)");
        return true;
    }

    @Override
    public void onLoad(String mixinPackage) {}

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
