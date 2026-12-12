package dev.lull.optsupport;

import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Items another mod draws its own way at vanilla's {@code renderModelLists} call. A captured item never reaches that
 * call, so those stay on vanilla's path: held items with Punchy installed (hand and fishing rod effects), and
 * Starcatcher's golden items (a second pass with its own shader).
 */
final class ForeignItemHooks {
    private ForeignItemHooks() {}

    private static final boolean PUNCHY = loaded("punchy") || loaded("punchy_moves");
    private static final MethodHandle GOLDEN = golden();

    static boolean owns(ItemStack stack, ItemDisplayContext ctx) {
        if (PUNCHY && (ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND)) return true;
        if (GOLDEN == null) return false;
        try {
            return (boolean) GOLDEN.invokeExact(stack);
        } catch (Throwable t) {
            throw new IllegalStateException("Starcatcher's golden item test failed", t);
        }
    }

    private static boolean loaded(String id) {
        return ModList.get() != null && ModList.get().isLoaded(id);
    }

    private static MethodHandle golden() {
        if (!loaded("starcatcher")) return null;
        try {
            return MethodHandles.publicLookup().findStatic(Class.forName("com.wdiscute.starcatcher.fish.Rarity"), "isGolden",
                    MethodType.methodType(boolean.class, ItemStack.class));
        } catch (ReflectiveOperationException e) {
            System.out.println("[sleep/itemgpu] Starcatcher's golden item test was not found, golden items lose their effect: " + e);
            return null;
        }
    }
}
