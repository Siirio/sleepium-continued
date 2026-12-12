// Ported from gbf 1.0.2 (com.moepus), GNU LGPL 3.0; see NOTICE.md
package dev.lull.merged.geofast;

/** Every GeoRenderer has a bone plan; the full one unless it says otherwise */
public interface PlanProvider {
   default BonePlan sleep$getBonePlan() {
      return BonePlan.FULL;
   }
}
