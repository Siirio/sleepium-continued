package dev.lull.nat.zlib;

import dev.lull.nat.NativeLoader;
import dev.lull.optsupport.GameDefaults;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * sleepium-native-zlib.mixins.json: region files and packets through the Rust zlib. On by default,
 * -Dlab.native.zlib=false (or the same line in config/sleepium.properties) switches it off. On a computer the library is
 * not built for, left out; else an unusable library stops the game. Decided once, at startup.
 */
public final class ZlibMixinPlugin implements IMixinConfigPlugin {
    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        GameDefaults.ensure();   // the player's settings file is read before any switch
        if (!Boolean.parseBoolean(System.getProperty("lab.native.zlib", "true"))) return false;
        if (NativeLoader.hardwareProblem() != null) return false;
        NativeLoader.require("native compression (-Dlab.native.zlib=false switches it off)");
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
