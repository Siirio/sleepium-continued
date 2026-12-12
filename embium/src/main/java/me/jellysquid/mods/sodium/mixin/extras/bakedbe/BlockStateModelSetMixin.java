package me.jellysquid.mods.sodium.mixin.extras.bakedbe;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.embeddedt.embeddium.extras.bakedbe.config.Option;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.model.BlockEntityStateModel;
import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.BlockEntityModelsManager;
import org.embeddedt.embeddium.extras.bakedbe.resources.ResourceUtil;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({BlockModelShaper.class})
public abstract class BlockStateModelSetMixin {
   @Unique private final BlockEntityModelsManager blockEntityModelsManager = new BlockEntityModelsManager();
   @Unique private final ResourceLocation missingTexture = ResourceLocation.tryParse("minecraft:missingno");
   @Shadow
   private ModelManager modelManager;

   @ModifyReturnValue(
      method = {"getBlockModel"},
      at = {@At("RETURN")}
   )
   public BakedModel embbe$getBlockStateModel(BakedModel original, BlockState state) {
      if (state.hasBlockEntity() && SettingsManager.MOD_TOGGLE.getValue()) {
         try {
            String group = Registry.getGroup(state);
            if (group == null) {
               return original;
            } else {
               Option<Boolean> toggle = SettingsManager.GROUP_TOGGLE_SETTINGS.get(group);
               if (toggle != null && !toggle.getValue()) {
                  return original;
               } else {
                  BakedModel model = ResourceUtil.getModel(state);
                  if (model == null) {
                     if (original == null) {
                        original = new BlockEntityStateModel(ResourceUtil.getSprite(this.missingTexture));
                     }

                     model = this.blockEntityModelsManager.getBlockModel(state, original, group);
                  }

                  return model != null ? model : original;
               }
            }
         } catch (Exception var6) {
            return original;
         }
      } else {
         return original;
      }
   }
}
