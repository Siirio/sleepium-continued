package dev.lull.opt;

import dev.lull.net.WireWrites;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

/** Every packet writes VarInts: see {@link WireWrites}. */
@Mixin(FriendlyByteBuf.class)
public abstract class FriendlyWriteMixin {
    @Shadow @Final private ByteBuf source;

    /**
     * @author Sleepium Continued
     * @reason the same bytes, one buffer write instead of one per byte
     */
    @Overwrite
    public FriendlyByteBuf writeVarInt(int value) {
        WireWrites.varInt(source, value);
        return (FriendlyByteBuf) (Object) this;
    }
}
