package dev.lull.opt;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * Emberlens keeps a second boolean (shadowsEnabled) alive to the end of beginLevelRendering; Oculus has only one
 * (changed), and Colorwheel captures it by type, so with Emberlens its injection fails and the game crashes on load.
 * The mixin is empty: OptMixinPlugin.preApply retypes that local's debug entry before any injector reads it, so one
 * boolean is found, as with Oculus. No instruction changes.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisRenderingPipeline", remap = false)
public abstract class IrisPipelineLocalsMixin {
}
