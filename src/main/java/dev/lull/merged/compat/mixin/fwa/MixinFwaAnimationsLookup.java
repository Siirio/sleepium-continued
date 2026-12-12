package dev.lull.merged.compat.mixin.fwa;

import dev.lull.merged.compat.core.FwaLod;
import fr.madu59.fwa.Animations;
import fr.madu59.fwa.Animations.Bucket;
import fr.madu59.fwa.anims.Animation;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
   value = {Animations.class},
   remap = false
)
public abstract class MixinFwaAnimationsLookup {
   @Shadow
   @Final
   private ConcurrentHashMap<Long, Bucket> perSectionMap;
   @Unique
   private volatile byte[] sleepc$sections = new byte[16384];
   @Unique
   private int sleepc$marked;

   @Unique
   private static int sleepc$slot(long sectionKey) {
      long mixed = sectionKey * -7046029254386353131L;
      return (int)(mixed >>> 50);
   }

   @Inject(
      method = {"removeAt(Lnet/minecraft/core/SectionPos;)V", "removeChunk", "clear"},
      at = {@At("HEAD")}
   )
   private void sleepc$sectionsChanged(CallbackInfo ci) {
      FwaLod.changed();
   }

   @Inject(
      method = {"add"},
      at = {@At("HEAD")}
   )
   private void sleepc$markSection(BlockPos pos, Animation animation, CallbackInfo ci) {
      FwaLod.changed();
      synchronized (this.perSectionMap) {
         byte[] sections = this.sleepc$sections;
         int slot = sleepc$slot(SectionPos.asLong(pos));
         if (sections[slot] == 0) {
            if (++this.sleepc$marked <= 4096) {
               sections[slot] = 1;
            } else {
               byte[] fresh = new byte[16384];
               int marked = 1;
               fresh[slot] = 1;

               for (Long key : this.perSectionMap.keySet()) {
                  int other = sleepc$slot(key);
                  if (fresh[other] == 0) {
                     fresh[other] = 1;
                     marked++;
                  }
               }

               this.sleepc$marked = marked;
               this.sleepc$sections = fresh;
            }
         }
      }
   }

   @Overwrite
   public Animation getAt(BlockPos blockPos) {
      long key = SectionPos.asLong(blockPos);
      if (this.sleepc$sections[sleepc$slot(key)] == 0) {
         return null;
      } else {
         Bucket bucket = this.perSectionMap.get(key);
         return bucket == null ? null : bucket.get(blockPos);
      }
   }

   @Overwrite
   public boolean containsAt(BlockPos blockPos) {
      long key = SectionPos.asLong(blockPos);
      if (this.sleepc$sections[sleepc$slot(key)] == 0) {
         return false;
      } else {
         Bucket bucket = this.perSectionMap.get(key);
         return bucket != null && bucket.containsKey(blockPos);
      }
   }
}
