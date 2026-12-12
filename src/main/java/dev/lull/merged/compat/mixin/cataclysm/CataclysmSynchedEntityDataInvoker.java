package dev.lull.merged.compat.mixin.cataclysm;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.syncher.SynchedEntityData.DataItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin({SynchedEntityData.class})
public interface CataclysmSynchedEntityDataInvoker {
   @Invoker("getItem")
   <T> DataItem<T> sleepc$getItem(EntityDataAccessor<T> var1);
}
