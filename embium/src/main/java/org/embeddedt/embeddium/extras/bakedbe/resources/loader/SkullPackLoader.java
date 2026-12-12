package org.embeddedt.embeddium.extras.bakedbe.resources.loader;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.embeddedt.embeddium.extras.bakedbe.util.blockentity.SkullBlockUtil;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public class SkullPackLoader extends SimpleJsonResourceReloadListener {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

   public SkullPackLoader() {
      super(GSON, "blocks/obe_skulls");
   }

   protected void apply(Map<ResourceLocation, JsonElement> prepared, ResourceManager resourceManager, ProfilerFiller profilerFiller) {
      SkullBlockUtil.BUILT_IN_TEXTURES.clear();

      for (Entry<ResourceLocation, JsonElement> entry : prepared.entrySet()) {
         ResourceLocation fileResourceLocation = entry.getKey();
         if (fileResourceLocation.getPath().equals("config")) {
            JsonElement element = entry.getValue();
            if (element.isJsonObject()) {
               JsonObject jsonObject = element.getAsJsonObject();

               for (Entry<String, JsonElement> jsonEntry : jsonObject.entrySet()) {
                  String skullType = jsonEntry.getKey();
                  String texturePath = jsonEntry.getValue().getAsString();
                  ResourceLocation textureLocation = ResourceLocation.tryParse(texturePath);
                  if (textureLocation != null) {
                     SkullBlockUtil.BUILT_IN_TEXTURES.put(skullType, textureLocation);
                  }
               }
            }
         }
      }
   }
}
