package dev.lull.nat.zlib.mixin;

import dev.lull.nat.Zlib;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import java.io.IOException;
import net.minecraft.network.CompressionEncoder;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A packet at or over the threshold is deflated in Rust; smaller and oversized ones stay vanilla's to handle. */
@Mixin(CompressionEncoder.class)
public abstract class PacketDeflateMixin {
    @Shadow private int threshold;

    @Inject(method = "encode(Lio/netty/channel/ChannelHandlerContext;Lio/netty/buffer/ByteBuf;Lio/netty/buffer/ByteBuf;)V",
            at = @At("HEAD"), cancellable = true)
    private void sleep$nativeDeflate(ChannelHandlerContext context, ByteBuf packet, ByteBuf out, CallbackInfo callback)
            throws IOException {
        int length = packet.readableBytes();
        if (length < threshold || length > 8388608) return;
        byte[] plain = new byte[length];
        packet.readBytes(plain);
        new FriendlyByteBuf(out).writeVarInt(length);
        Zlib.deflate(plain, 0, length, (compressed, written) -> out.writeBytes(compressed.slice(0, written)));
        callback.cancel();
    }
}
