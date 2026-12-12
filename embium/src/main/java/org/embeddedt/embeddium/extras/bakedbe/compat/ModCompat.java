package org.embeddedt.embeddium.extras.bakedbe.compat;

import org.embeddedt.embeddium.extras.bakedbe.BakedBlockEntities;
import org.embeddedt.embeddium.extras.bakedbe.compat.biomeswevegone.BiomesWeveGoneCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.blueprint.BlueprintCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.fancyworldanimations.FancyWorldAnimationsCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.emf.EMFCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.entityculling.EntityCullingCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.iris.IrisCompat;
import org.embeddedt.embeddium.extras.bakedbe.compat.vanillabackport.VanillaBackportCompat;
import org.embeddedt.embeddium.extras.bakedbe.config.SettingsManager;
import org.embeddedt.embeddium.extras.bakedbe.platform.PlatformHelper;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.level.block.state.BlockState;

public class ModCompat {
   private static final boolean isIrisLoaded = PlatformHelper.isModLoaded("iris") || PlatformHelper.isModLoaded("oculus");
   private static final boolean isSodiumLoaded = PlatformHelper.isModLoaded("sodium") || PlatformHelper.isModLoaded("embeddium");
   private static boolean isEMFLoaded = PlatformHelper.isModLoaded("entity_model_features");
   private static final List<String> incompatibleMods = Arrays.asList("vulkanmod", "optifine", "optifabric");

   public static void init() {
      runSafe("blueprint", () -> BlueprintCompat.init());
      runSafe("entityculling", () -> EntityCullingCompat.init());
      runSafe("vanillabackport", () -> VanillaBackportCompat.init());
      runSafe("biomeswevegone", () -> BiomesWeveGoneCompat.init());
      runSafe("fwa", () -> FancyWorldAnimationsCompat.init());
   }

   private static void runSafe(String modId, Runnable runnable) {
      if (PlatformHelper.isModLoaded(modId)) {
         try {
            runnable.run();
         } catch (Error var3) {
            BakedBlockEntities.LOGGER
               .warn("Incompatible version of {} used, if you are using the latest one, this part is skipped.", PlatformHelper.getModName(modId));
         }
      }
   }

   public static void onWorldLoad() {
   }

   public static boolean isIrisLoaded() {
      return isIrisLoaded;
   }

   public static boolean isSodiumLoaded() {
      return isSodiumLoaded;
   }

   public static boolean isEMFLoaded() {
      return isEMFLoaded;
   }

   public static boolean isShadowPass() {
      return isIrisLoaded() ? IrisCompat.isShadowPass() : false;
   }

   public static void applyEMFRestPose(ModelPart root, BlockState state) {
      if (isEMFLoaded() && SettingsManager.EMF_COMPAT.getValue() && state != null) {
         try {
            EMFCompat.applyRestPose(root, state);
         } catch (Error var3) {
            BakedBlockEntities.LOGGER.warn("Incompatible version of EMF used, if you are using the latest one, this part is skipped.");
            isEMFLoaded = false;
         }
      }
   }

   public static boolean isIncompatibilityDetected() {
      for (String mod : incompatibleMods) {
         if (PlatformHelper.isModLoaded(mod)) {
            return true;
         }
      }

      return false;
   }

   public static String getIncompatibleMod() {
      for (String mod : incompatibleMods) {
         if (PlatformHelper.isModLoaded(mod)) {
            return PlatformHelper.getModName(mod);
         }
      }

      return null;
   }
}
