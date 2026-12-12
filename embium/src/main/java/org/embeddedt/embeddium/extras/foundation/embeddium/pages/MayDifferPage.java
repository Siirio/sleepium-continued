package org.embeddedt.embeddium.extras.foundation.embeddium.pages;

import com.google.common.collect.ImmutableList;
import me.jellysquid.mods.sodium.client.gui.options.OptionGroup;
import me.jellysquid.mods.sodium.client.gui.options.OptionImpl;
import me.jellysquid.mods.sodium.client.gui.options.OptionPage;
import me.jellysquid.mods.sodium.client.gui.options.control.TickBoxControl;
import me.jellysquid.mods.sodium.client.gui.options.storage.SodiumOptionsStorage;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;
import org.embeddedt.embeddium.client.gui.options.OptionIdentifier;
import org.embeddedt.embeddium.extras.EmbyConfig;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** "Maybe same as vanilla": the culls whose result can differ from vanilla, each with its own switch. */
public class MayDifferPage extends OptionPage {
   private static final SodiumOptionsStorage STORAGE = new SodiumOptionsStorage();

   public MayDifferPage() {
      super(OptionIdentifier.create("embeddium", "may_differ"), Component.translatable("embeddium.options.may_differ.page"), create());
   }

   private static ImmutableList<OptionGroup> create() {
      var groups = ImmutableList.<OptionGroup>builder().add(OptionGroup.createBuilder()
            .add(row("occlusion_angle", EmbyConfig.occlusionAngleCulling,
                  () -> EmbyConfig.occlusionAngleCullingCache, v -> EmbyConfig.occlusionAngleCullingCache = v))
            .add(row("model_back_face", EmbyConfig.modelBackFaceCulling,
                  () -> EmbyConfig.modelBackFaceCullingCache, v -> EmbyConfig.modelBackFaceCullingCache = v))
            .add(row("break_particles", EmbyConfig.farBreakParticleCulling,
                  () -> EmbyConfig.farBreakParticleCullingCache, v -> EmbyConfig.farBreakParticleCullingCache = v))
            .add(row("far_sounds", EmbyConfig.farSoundCulling,
                  () -> EmbyConfig.farSoundCullingCache, v -> EmbyConfig.farSoundCullingCache = v))
            .build());
      if (org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntitiesGate.active()) {
         groups.addAll(BakedBlockEntitiesGroups.create());
      }
      return groups.build();
   }

   private static OptionImpl<?, Boolean> row(String key, BooleanValue value, BooleanSupplier get, Consumer<Boolean> apply) {
      return OptionImpl.createBuilder(boolean.class, STORAGE)
            .setName(Component.translatable("embeddium.options.may_differ." + key + ".name"))
            .setTooltip(Component.translatable("embeddium.options.may_differ." + key + ".tooltip"))
            .setControl(TickBoxControl::new)
            .setBinding((options, v) -> {
               value.set(v);
               EmbyConfig.SPECS.save();
               apply.accept(v);
            }, options -> get.getAsBoolean())
            .build();
   }
}
