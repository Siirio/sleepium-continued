package dev.lull.net;

import dev.lull.nat.Zstd;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.handler.codec.CorruptedFrameException;
import io.netty.handler.codec.EncoderException;
import java.nio.ByteBuffer;

/**
 * Container flag 2 of {@link Coalesce}: {@code [VarInt plain length][one flushed block of the connection's zstd stream]}.
 * One direction of one connection, event loop only.
 */
final class ZstdStream {
    static final int LEVEL = Integer.getInteger("lab.net.zstdLevel", 3);

    private final boolean compressing;
    private long handle;

    private ZstdStream(boolean compressing, long handle) {
        if (handle == 0) throw new IllegalStateException("sleep coalesce: no zstd context");
        this.compressing = compressing;
        this.handle = handle;
    }

    static ZstdStream compressor() {
        return new ZstdStream(true, Zstd.newCompressor(LEVEL));
    }

    static ZstdStream decompressor() {
        return new ZstdStream(false, Zstd.newDecompressor());
    }

    /** the plain length and the block for these frames; {@code plain} must be direct and is left unread */
    ByteBuf compress(ByteBufAllocator alloc, ByteBuf plain) {
        int n = plain.readableBytes();
        // ZSTD_compressBound plus the flushed blocks' headers
        int room = n + (n >>> 8) + 512;
        ByteBuf body = alloc.directBuffer(room + 5);
        boolean done = false;
        try {
            Coalesce.writeVarInt(body, n);
            ByteBuffer source = plain.nioBuffer(plain.readerIndex(), n).slice();
            ByteBuffer target = body.nioBuffer(body.writerIndex(), room).slice();
            int written = Zstd.compress(handle, source, n, target, room);
            if (written < 0) throw new EncoderException("sleep coalesce: zstd could not compress " + n + " bytes");
            body.writerIndex(body.writerIndex() + written);
            done = true;
            return body;
        } finally {
            if (!done) body.release();
        }
    }

    /** the frames of a container's body; {@code max} bounds what a hostile length can allocate */
    ByteBuf decompress(ByteBufAllocator alloc, ByteBuf body, int max) {
        int[] len = new int[1];
        int plainLength = Coalesce.peekVarInt(body, len);
        if (plainLength <= 0 || plainLength > max) throw new CorruptedFrameException("sleep coalesce: zstd container of " + plainLength + " bytes");
        body.skipBytes(len[0]);
        int n = body.readableBytes();
        ByteBuf packed = alloc.directBuffer(n);
        ByteBuf plain = alloc.directBuffer(plainLength);
        boolean done = false;
        try {
            packed.writeBytes(body);
            int written = Zstd.decompress(handle, packed.nioBuffer(0, n).slice(), n, plain.nioBuffer(0, plainLength).slice(), plainLength);
            if (written != plainLength) throw new CorruptedFrameException("sleep coalesce: bad zstd block of " + n + " bytes");
            plain.writerIndex(plainLength);
            done = true;
            return plain;
        } finally {
            packed.release();
            if (!done) plain.release();
        }
    }

    void close() {
        if (handle == 0) return;
        if (compressing) Zstd.freeCompressor(handle);
        else Zstd.freeDecompressor(handle);
        handle = 0;
    }
}
