package org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity;

import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.ext.BlockEntityExt;
import org.embeddedt.embeddium.extras.bakedbe.renderer.blockentity.sign.ext.SignTextExt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class SpecialBlockEntityRenderingManager {
   public static boolean shouldSkipRendering(BlockEntity be) {
      if (!SettingsManager.MOD_TOGGLE.getValue()) {
         return false;
      } else {
         switch (((BlockEntityExt)be).embbe$specialKind()) {
            case 1:
               return SettingsManager.OPTIMISED_SIGNS.getValue()
                  && ((BlockEntityExt)be).embbe$isSupported()
                  && !((BlockEntityExt)be).embbe$forceEntity()
                  && !((BlockEntityExt)be).embbe$renderBoth()
                  && ((BlockEntityExt)be).embbe$isEnabled()
                  && isEmpty((SignBlockEntity)be);
            case 2:
               return SettingsManager.OPTIMISED_BEACONS.getValue() && ((BeaconBlockEntity)be).getBeamSections().isEmpty();
            case 3:
               return SettingsManager.OPTIMISED_CAMPFIRES.getValue() && isContainerEmpty(((CampfireBlockEntity)be).getItems());
            case 4:
               return false;
            case 5:
               SpawnerBlockEntity spawnerBe = (SpawnerBlockEntity)be;
               return SettingsManager.OPTIMISED_SPAWNERS.getValue()
                  && spawnerBe.getSpawner()
                     .getOrCreateNextSpawnData(spawnerBe.getLevel(), spawnerBe.getLevel().getRandom(), spawnerBe.getBlockPos())
                     .getEntityToSpawn()
                     .getString("id")
                     .isEmpty();
            case 6:
               return false;
            case 7:
               BrushableBlockEntity brushableBe = (BrushableBlockEntity)be;
               return SettingsManager.OPTIMISED_BRUSHABLES.getValue()
                  && (
                     brushableBe.getHitDirection() == null
                        || brushableBe.getItem().isEmpty()
                        || (Integer)brushableBe.getBlockState().getValue(BlockStateProperties.DUSTED) <= 0
                  );
            default:
               return false;
         }
      }
   }

   private static boolean isContainerEmpty(NonNullList<ItemStack> items) {
      for (int i = 0; i < items.size(); i++) {
         if (!((ItemStack)items.get(i)).isEmpty()) {
            return false;
         }
      }

      return true;
   }

   private static boolean isEmpty(SignBlockEntity be) {
      LocalPlayer player = Minecraft.getInstance().player;
      return !hasMessage(be.getText(true), player) && !hasMessage(be.getText(false), player);
   }

   private static boolean hasMessage(SignText text, LocalPlayer player) {
      return text != null && ((SignTextExt)text).embbe$hasMessage(player);
   }
}
