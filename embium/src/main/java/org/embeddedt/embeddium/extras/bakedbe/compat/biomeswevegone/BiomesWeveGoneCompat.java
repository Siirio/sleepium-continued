package org.embeddedt.embeddium.extras.bakedbe.compat.biomeswevegone;

import org.embeddedt.embeddium.extras.bakedbe.registry.Registry;

public class BiomesWeveGoneCompat {
   public static void init() {
      Registry.tryRegisterBlockEntityType("sign", "biomeswevegone", "sign");
      Registry.tryRegisterBlockEntityType("hanging_sign", "biomeswevegone", "hanging_sign");
   }
}
