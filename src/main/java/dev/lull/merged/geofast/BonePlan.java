// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;

@FunctionalInterface
/** Which bones a renderer has to walk */
public interface BonePlan {
   BonePlan FULL = bone -> Visit.RENDER;

   default void prepare(BakedGeoModel model, boolean hasPerBoneLayers) {
   }

   Visit classify(GeoBone var1);
}
