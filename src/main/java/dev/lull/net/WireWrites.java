package dev.lull.net;

import io.netty.buffer.ByteBuf;

/**
 * The bytes of vanilla's FriendlyByteBuf.writeVarInt with one write in place of one per byte. The idea is Krypton's;
 * written anew. Used by opt/FriendlyWriteMixin. (Strings stay vanilla's: netty's direct UTF-8 write measured 4-5 times
 * slower than the JDK's getBytes and copy.)
 */
public final class WireWrites {
    private WireWrites() {}

    /** one write of the VarInt's whole length in place of one per byte */
    public static void varInt(ByteBuf out, int value) {
        if ((value & 0xFFFFFF80) == 0) {
            out.writeByte(value);
        } else if ((value & 0xFFFFC000) == 0) {
            out.writeShort((value & 0x7F | 0x80) << 8 | value >>> 7);
        } else if ((value & 0xFFE00000) == 0) {
            out.writeMedium((value & 0x7F | 0x80) << 16 | (value >>> 7 & 0x7F | 0x80) << 8 | value >>> 14);
        } else {
            int four = (value & 0x7F | 0x80) << 24 | (value >>> 7 & 0x7F | 0x80) << 16 | (value >>> 14 & 0x7F | 0x80) << 8;
            if ((value & 0xF0000000) == 0) {
                out.writeInt(four | value >>> 21);
            } else {
                out.writeInt(four | value >>> 21 & 0x7F | 0x80);
                out.writeByte(value >>> 28);
            }
        }
    }
}
